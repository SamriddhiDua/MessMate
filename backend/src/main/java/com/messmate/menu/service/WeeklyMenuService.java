package com.messmate.menu.service;

import com.messmate.menu.MenuDtos.*;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WeeklyMenuService {
    private final JdbcTemplate db;
    public WeeklyMenuService(JdbcTemplate db) { this.db = db; }

    public List<WeeklyMenu> published(UUID campus, UUID hostel, LocalDate date, boolean history) {
        if(!history) return effectiveId(campus,hostel,date).map(id->List.of(get(id))).orElseGet(List::of);
        String sql = "SELECT id FROM weekly_menus WHERE campus_id=? AND (hostel_id IS NULL OR hostel_id=?) AND status IN ('PUBLISHED','ARCHIVED') AND published_at IS NOT NULL ORDER BY CASE WHEN recurring THEN 1 ELSE 0 END, week_start DESC, version DESC";
        List<UUID> ids = db.queryForList(sql, UUID.class, campus, hostel);
        return ids.stream().map(this::get).toList();
    }
    public Optional<UUID> effectiveId(UUID campus,UUID hostel,LocalDate date) {
        // The original V5 illustrative seed yields to a real template. Other published dated versions take precedence.
        return db.queryForList("SELECT id FROM weekly_menus WHERE campus_id=? AND (hostel_id IS NULL OR hostel_id=?) AND status='PUBLISHED' AND (recurring=TRUE OR (week_start<=? AND week_start>?)) ORDER BY CASE WHEN recurring THEN 1 WHEN id='00000000-0000-0000-0000-000000000005' THEN 2 ELSE 0 END, CASE WHEN hostel_id IS NULL THEN 1 ELSE 0 END, week_start DESC,version DESC LIMIT 1",
            UUID.class,campus,hostel,Date.valueOf(date),Date.valueOf(date.minusDays(7))).stream().findFirst();
    }
    public List<WeeklyMenu> all(UUID campus) { return db.queryForList("SELECT id FROM weekly_menus WHERE campus_id=? ORDER BY week_start DESC,version DESC", UUID.class, campus).stream().map(this::get).toList(); }
    public WeeklyMenu get(UUID id) {
        var rows = db.query("SELECT * FROM weekly_menus WHERE id=?", (rs,n) -> {
            Date week=rs.getDate("week_start");
            return new WeeklyMenu(id,rs.getObject("campus_id",UUID.class),rs.getObject("hostel_id",UUID.class),week==null?null:week.toLocalDate(),rs.getInt("version"),rs.getString("status"),rs.getString("provenance"),rs.getString("source_description"),meals(id),rs.getBoolean("recurring"),rs.getString("menu_name"));
        },id);
        if (rows.isEmpty()) throw new NoSuchElementException("Menu not found");
        return rows.getFirst();
    }
    private List<Meal> meals(UUID id) {
        Map<UUID,List<String>> tags=new HashMap<>();
        db.query("SELECT t.menu_item_id,t.dietary_tag_code FROM menu_item_dietary_tags t JOIN menu_items i ON i.id=t.menu_item_id JOIN menu_meals m ON m.id=i.meal_id WHERE m.weekly_menu_id=? ORDER BY t.dietary_tag_code",
            (org.springframework.jdbc.core.RowCallbackHandler)rs->tags.computeIfAbsent(rs.getObject(1,UUID.class),k->new ArrayList<>()).add(rs.getString(2)),id);
        record ItemRow(UUID meal,Item item) {}
        var itemRows=db.query("SELECT i.* FROM menu_items i JOIN menu_meals m ON m.id=i.meal_id WHERE m.weekly_menu_id=? ORDER BY i.meal_id,i.sort_order",
            (rs,n)->new ItemRow(rs.getObject("meal_id",UUID.class),new Item(rs.getString("name"),rs.getString("description"),tags.getOrDefault(rs.getObject("id",UUID.class),List.of()))),id);
        Map<UUID,List<Item>> items=new HashMap<>();
        for(ItemRow row:itemRows) items.computeIfAbsent(row.meal(),k->new ArrayList<>()).add(row.item());
        return db.query("SELECT * FROM menu_meals WHERE weekly_menu_id=? ORDER BY day_of_week,CASE meal_type WHEN 'BREAKFAST' THEN 1 WHEN 'LUNCH' THEN 2 WHEN 'EVENING_SNACKS' THEN 3 ELSE 4 END", (rs,n) -> {
            UUID meal = rs.getObject("id",UUID.class);
            Time start=rs.getTime("starts_at"), end=rs.getTime("ends_at");
            return new Meal(rs.getInt("day_of_week"),MealType.valueOf(rs.getString("meal_type")),start==null?null:start.toLocalTime(),end==null?null:end.toLocalTime(),items.getOrDefault(meal,List.of()));
        },id);
    }
    @Transactional public WeeklyMenu create(MenuInput input, UUID author) {
        validate(input);
        db.queryForObject("SELECT id FROM campuses WHERE id=? FOR UPDATE",UUID.class,input.campusId());
        if(input.hostelId()!=null && db.queryForObject("SELECT count(*) FROM hostels WHERE id=? AND campus_id=?",Integer.class,input.hostelId(),input.campusId())!=1) throw new IllegalArgumentException("Hostel must belong to the selected campus.");
        boolean recurring=Boolean.TRUE.equals(input.recurring());
        Date week=recurring?null:Date.valueOf(input.weekStart());
        Integer version=db.queryForObject("SELECT COALESCE(MAX(version),0)+1 FROM weekly_menus WHERE campus_id=? AND hostel_id IS NOT DISTINCT FROM CAST(? AS uuid) AND recurring=? AND week_start IS NOT DISTINCT FROM CAST(? AS date)",Integer.class,input.campusId(),input.hostelId(),recurring,week);
        UUID id=UUID.randomUUID();
        db.update("INSERT INTO weekly_menus(id,campus_id,hostel_id,week_start,version,status,provenance,source_description,created_by,recurring,menu_name) VALUES (?,?,?,?,?,'DRAFT',?,?,?,?,?)",id,input.campusId(),input.hostelId(),week,version,input.provenance().name(),input.sourceDescription(),author,recurring,input.menuName());
        writeMeals(id,input.meals()); return get(id);
    }
    @Transactional public WeeklyMenu update(UUID id, MenuInput input) {
        validate(input); lock(id); WeeklyMenu old=get(id);
        if(!old.status().equals("DRAFT")) throw new IllegalStateException("Published and archived versions cannot be edited. Create a new draft.");
        if(!old.campusId().equals(input.campusId()) || !Objects.equals(old.hostelId(),input.hostelId()) || !Objects.equals(old.weekStart(),input.weekStart()) || old.recurring()!=Boolean.TRUE.equals(input.recurring())) throw new IllegalArgumentException("Create a new draft to change the campus, hostel or recurrence.");
        db.update("UPDATE weekly_menus SET provenance=?,source_description=?,menu_name=?,updated_at=CURRENT_TIMESTAMP WHERE id=? AND status='DRAFT'",input.provenance().name(),input.sourceDescription(),input.menuName(),id);
        db.update("DELETE FROM menu_meals WHERE weekly_menu_id=?",id); writeMeals(id,input.meals()); return get(id);
    }
    @Transactional public WeeklyMenu publish(UUID id) {
        lock(id); WeeklyMenu menu=get(id); if(!menu.status().equals("DRAFT")) throw new IllegalStateException("Only drafts can be published.");
        if(menu.meals().stream().noneMatch(m->!m.items().isEmpty())) throw new IllegalArgumentException("Add at least one food item before publishing.");
        db.queryForObject("SELECT id FROM campuses WHERE id=? FOR UPDATE",UUID.class,menu.campusId());
        db.update("UPDATE weekly_menus SET status='ARCHIVED',updated_at=CURRENT_TIMESTAMP WHERE campus_id=? AND hostel_id IS NOT DISTINCT FROM CAST(? AS uuid) AND recurring=? AND week_start IS NOT DISTINCT FROM CAST(? AS date) AND status='PUBLISHED'",menu.campusId(),menu.hostelId(),menu.recurring(),menu.weekStart()==null?null:Date.valueOf(menu.weekStart()));
        db.update("UPDATE weekly_menus SET status='PUBLISHED',published_at=CURRENT_TIMESTAMP,updated_at=CURRENT_TIMESTAMP WHERE id=? AND status='DRAFT'",id); return get(id);
    }
    @Transactional public WeeklyMenu archive(UUID id) {
        lock(id); get(id); db.update("UPDATE weekly_menus SET status='ARCHIVED',updated_at=CURRENT_TIMESTAMP WHERE id=?",id); return get(id);
    }
    private void lock(UUID id) {
        if(db.queryForList("SELECT id FROM weekly_menus WHERE id=? FOR UPDATE",UUID.class,id).isEmpty()) throw new NoSuchElementException("Menu not found");
    }
    private void validate(MenuInput input) {
        if(Boolean.TRUE.equals(input.recurring())) {
            if(input.weekStart()!=null || input.menuName()==null || input.menuName().isBlank()) throw new IllegalArgumentException("Recurring menus require a name and no week start.");
        } else if(input.weekStart()==null || input.weekStart().getDayOfWeek().getValue()!=1) throw new IllegalArgumentException("Week start must be a Monday.");
        Set<String> meals=new HashSet<>();
        Set<String> tags=new HashSet<>(db.queryForList("SELECT code FROM dietary_tags",String.class));
        for(Meal m:input.meals()) {
            if(!meals.add(m.dayOfWeek()+":"+m.mealType())) throw new IllegalArgumentException("Duplicate meal for the same day.");
            if(m.startsAt()!=null && m.endsAt()!=null && !m.endsAt().isAfter(m.startsAt())) throw new IllegalArgumentException("Meal end must follow its start.");
            for(Item i:m.items()) if(i.tags()!=null && !tags.containsAll(i.tags())) throw new IllegalArgumentException("Unknown dietary tag.");
        }
    }
    private void writeMeals(UUID menu,List<Meal> meals) {
        for(Meal meal:meals) {
            UUID mid=UUID.randomUUID(); db.update("INSERT INTO menu_meals(id,weekly_menu_id,day_of_week,meal_type,starts_at,ends_at) VALUES (?,?,?,?,?,?)",mid,menu,meal.dayOfWeek(),meal.mealType().name(),meal.startsAt(),meal.endsAt());
            int order=0; for(Item item:meal.items()) { UUID iid=UUID.randomUUID(); db.update("INSERT INTO menu_items(id,meal_id,name,description,sort_order) VALUES (?,?,?,?,?)",iid,mid,item.name().trim(),item.description(),order++);
                if(item.tags()!=null) for(String tag:new HashSet<>(item.tags())) db.update("INSERT INTO menu_item_dietary_tags(menu_item_id,dietary_tag_code) VALUES (?,?)",iid,tag);
            }
        }
    }
}
