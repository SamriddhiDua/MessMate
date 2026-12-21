package com.messmate.prototype;

import com.messmate.prototype.PrototypeDtos.*;
import com.messmate.menu.service.WeeklyMenuService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PrototypeService {
    private static final ZoneId CAMPUS_ZONE=ZoneId.of("Asia/Kolkata");
    private static final BigDecimal ZERO=new BigDecimal("0.00");
    private final JdbcTemplate db;
    private final WeeklyMenuService menus;
    public PrototypeService(JdbcTemplate db,WeeklyMenuService menus) { this.db=db;this.menus=menus; }
    private record Student(UUID id,UUID campus,UUID hostel,BigDecimal budget,String diet) {}
    private Student student(String email) {
        var rows=db.query("SELECT id,campus_id,hostel_id,monthly_food_budget_inr,dietary_preference FROM users WHERE email=?",(r,n)->
            new Student(r.getObject("id",UUID.class),r.getObject("campus_id",UUID.class),r.getObject("hostel_id",UUID.class),r.getBigDecimal("monthly_food_budget_inr"),r.getString("dietary_preference")),email);
        if(rows.isEmpty() || rows.getFirst().campus()==null) throw problem(HttpStatus.CONFLICT,"Complete your campus profile first.");
        return rows.getFirst();
    }
    private ResponseStatusException problem(HttpStatus status,String message) { return new ResponseStatusException(status,message); }
    private LocalDate today() { return LocalDate.now(CAMPUS_ZONE); }
    private LocalDate monday(LocalDate day) { return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)); }
    private LocalDate month(LocalDate day) { return day.withDayOfMonth(1); }
    private BigDecimal sum(String sql,Object... args) { BigDecimal value=db.queryForObject(sql,BigDecimal.class,args);return value==null?ZERO:value; }
    private BigDecimal effectiveBudget(Student s,LocalDate first) {
        var amounts=db.queryForList("SELECT amount_inr FROM monthly_food_budgets WHERE user_id=? AND month_start=?",BigDecimal.class,s.id(),Date.valueOf(first));
        return amounts.isEmpty()?s.budget():amounts.getFirst();
    }
    private void lockStudent(UUID id) { db.queryForObject("SELECT id FROM users WHERE id=? FOR UPDATE",UUID.class,id); }

    public Radar radar(String email,LocalDate date) {
        Student s=student(email); LocalDate week=monday(date==null?today():date);
        Optional<UUID> menu=menus.effectiveId(s.campus(),s.hostel(),week);
        record Row(UUID id,int day,String type,String start,String provenance) {}
        List<Row> rows=menu.isEmpty()?List.of():db.query("SELECT mm.id,mm.day_of_week,mm.meal_type,mm.starts_at,wm.provenance FROM menu_meals mm JOIN weekly_menus wm ON wm.id=mm.weekly_menu_id WHERE wm.id=? ORDER BY mm.day_of_week,CASE mm.meal_type WHEN 'BREAKFAST' THEN 1 WHEN 'LUNCH' THEN 2 WHEN 'EVENING_SNACKS' THEN 3 ELSE 4 END",(r,n)->
            new Row(r.getObject("id",UUID.class),r.getInt("day_of_week"),r.getString("meal_type"),r.getString("starts_at"),r.getString("provenance")),menu.get());
        Set<String> seen=new HashSet<>(); List<MealSignal> meals=new ArrayList<>();
        for(Row row:rows) {
            if(!seen.add(row.day()+":"+row.type())) continue;
            var items=db.queryForList("SELECT name FROM menu_items WHERE meal_id=? ORDER BY sort_order",String.class,row.id());
            LocalDate occurrence=week.plusDays(row.day()-1);
            var signals=db.queryForList("SELECT signal FROM meal_feedback WHERE meal_id=? AND meal_date=?",String.class,row.id(),Date.valueOf(occurrence));
            String own=db.queryForList("SELECT signal FROM meal_feedback WHERE meal_id=? AND meal_date=? AND user_id=?",String.class,row.id(),Date.valueOf(occurrence),s.id()).stream().findFirst().orElse(null);
            int likes=Collections.frequency(signals,"LIKE"), skips=Collections.frequency(signals,"SKIP"), uninterested=Collections.frequency(signals,"NOT_INTERESTED");
            Integer gapScore=signals.size()<3?null:(int)Math.round(100.0*(skips+uninterested)/signals.size());
            String explanation=gapScore==null?"Insufficient data for a reliable signal.":(skips+uninterested)+" of "+signals.size()+" responses indicated a skip or lack of interest.";
            meals.add(new MealSignal(row.id(),occurrence,row.type(),row.start(),items,row.provenance(),signals.size(),likes,skips,uninterested,gapScore,own,explanation));
        }
        record Source(String name,boolean recurring,String description) {}
        Source source=menu.isEmpty()?new Source(null,false,null):db.queryForObject(
            "SELECT menu_name,recurring,source_description FROM weekly_menus WHERE id=?",
            (r,n)->new Source(r.getString("menu_name"),r.getBoolean("recurring"),r.getString("source_description")),menu.get());
        return new Radar(meals,alternatives(s),"RULE_BASED",source.name(),source.recurring(),source.description());
    }
    @Transactional public void feedback(String email,UUID meal,Signal signal,LocalDate requestedDate) {
        Student s=student(email);lockStudent(s.id());
        record Occurrence(UUID menu,int day,LocalDate week) {}
        var matches=db.query("SELECT mm.weekly_menu_id,mm.day_of_week,wm.week_start FROM menu_meals mm JOIN weekly_menus wm ON wm.id=mm.weekly_menu_id WHERE mm.id=? AND wm.campus_id=? AND (wm.hostel_id IS NULL OR wm.hostel_id=?) AND wm.status='PUBLISHED'",(r,n)->{
            Date week=r.getDate("week_start");return new Occurrence(r.getObject("weekly_menu_id",UUID.class),r.getInt("day_of_week"),week==null?null:week.toLocalDate());
        },meal,s.campus(),s.hostel());
        if(matches.isEmpty()) throw problem(HttpStatus.NOT_FOUND,"Published meal not found.");
        Occurrence match=matches.getFirst();
        LocalDate occurrence=requestedDate!=null?requestedDate:(match.week()==null?monday(today()):match.week()).plusDays(match.day()-1);
        if(occurrence.getDayOfWeek().getValue()!=match.day() || menus.effectiveId(s.campus(),s.hostel(),occurrence).filter(match.menu()::equals).isEmpty())
            throw problem(HttpStatus.NOT_FOUND,"Published meal not found for this date.");
        if(db.update("UPDATE meal_feedback SET signal=?,updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND meal_id=? AND meal_date=?",signal.name(),s.id(),meal,Date.valueOf(occurrence))==0)
            db.update("INSERT INTO meal_feedback(user_id,meal_id,meal_date,signal) VALUES (?,?,?,?)",s.id(),meal,Date.valueOf(occurrence),signal.name());
    }
    private List<Alternative> alternatives(Student s) {
        var dislikes=db.queryForList("SELECT lower(food_name) FROM student_food_preferences WHERE user_id=? AND preference_kind='DISLIKE'",String.class,s.id());
        BigDecimal monthly=effectiveBudget(s,month(today()));
        BigDecimal cap=monthly==null?null:monthly.divide(BigDecimal.valueOf(30),2,RoundingMode.DOWN);
        var options=db.query("SELECT i.id,i.name,i.price_inr,i.dietary_type,r.name AS restaurant FROM demo_restaurant_items i JOIN demo_restaurants r ON r.id=i.restaurant_id WHERE r.campus_id=? ORDER BY i.price_inr",(r,n)->
            new String[]{r.getObject("id",UUID.class).toString(),r.getString("name"),r.getBigDecimal("price_inr").toPlainString(),r.getString("dietary_type"),r.getString("restaurant")},s.campus());
        return options.stream().filter(a->cap==null || new BigDecimal(a[2]).compareTo(cap)<=0)
            .filter(a->s.diet()==null || s.diet().equals("OTHER") || a[3].equals("VEGAN") || (a[3].equals("VEGETARIAN") && !s.diet().equals("VEGAN")))
            .filter(a->dislikes.stream().noneMatch(d->a[1].toLowerCase(Locale.ROOT).contains(d)))
            .map(a->new Alternative(UUID.fromString(a[0]),a[1],a[4],new BigDecimal(a[2]),"Fits the recorded diet and daily budget estimate.","DEMO_DATA")).toList();
    }
    public List<Restaurant> restaurants(String email) {
        Student s=student(email);
        return db.query("SELECT * FROM demo_restaurants WHERE campus_id=? ORDER BY name",(r,n)->{
            UUID id=r.getObject("id",UUID.class);
            var items=db.query("SELECT * FROM demo_restaurant_items WHERE restaurant_id=? ORDER BY name",(i,k)->new CatalogueItem(i.getObject("id",UUID.class),i.getString("name"),i.getBigDecimal("price_inr"),i.getString("dietary_type")),id);
            return new Restaurant(id,r.getString("name"),r.getString("provenance"),items);
        },s.campus());
    }
    @Transactional public Group createGroup(String email,GroupInput input) {
        Student s=student(email);
        Integer valid=db.queryForObject("SELECT count(*) FROM demo_restaurants WHERE id=? AND campus_id=?",Integer.class,input.restaurantId(),s.campus());
        if(valid==null || valid==0) throw problem(HttpStatus.BAD_REQUEST,"Choose a restaurant from your campus catalogue.");
        UUID id=UUID.randomUUID(); String code=UUID.randomUUID().toString().replace("-","").substring(0,10).toUpperCase(Locale.ROOT);
        db.update("INSERT INTO group_orders(id,campus_id,owner_id,restaurant_id,name,invite_code,destination,status) VALUES (?,?,?,?,?,?,?,'OPEN')",id,s.campus(),s.id(),input.restaurantId(),input.name().trim(),code,input.destination().trim());
        db.update("INSERT INTO group_members(group_id,user_id) VALUES (?,?)",id,s.id());return group(s,id);
    }
    public List<GroupSummary> groups(String email) {
        Student s=student(email);
        return db.query("SELECT g.id,g.name,g.destination,g.status,r.name restaurant,EXISTS(SELECT 1 FROM group_members m WHERE m.group_id=g.id AND m.user_id=?) joined FROM group_orders g JOIN demo_restaurants r ON r.id=g.restaurant_id WHERE g.campus_id=? AND (g.status='OPEN' OR EXISTS(SELECT 1 FROM group_members m WHERE m.group_id=g.id AND m.user_id=?)) ORDER BY g.created_at DESC",(r,n)->
            new GroupSummary(r.getObject("id",UUID.class),r.getString("name"),r.getString("destination"),r.getString("restaurant"),r.getString("status"),r.getBoolean("joined")),s.id(),s.campus(),s.id());
    }
    @Transactional public Group join(String email,String code) {
        Student s=student(email);
        var ids=db.queryForList("SELECT id FROM group_orders WHERE invite_code=? AND campus_id=? AND status='OPEN' FOR UPDATE",UUID.class,code.trim().toUpperCase(Locale.ROOT),s.campus());
        if(ids.isEmpty()) throw problem(HttpStatus.NOT_FOUND,"Open group not found.");
        UUID id=ids.getFirst();if(!member(id,s.id())) db.update("INSERT INTO group_members(group_id,user_id) VALUES (?,?)",id,s.id());return group(s,id);
    }
    private boolean member(UUID group,UUID user) { return db.queryForObject("SELECT count(*) FROM group_members WHERE group_id=? AND user_id=?",Integer.class,group,user)>0; }
    private record GroupRow(UUID id,UUID owner,UUID restaurant,String status) {}
    private GroupRow groupRow(Student s,UUID id,boolean lock) {
        var rows=db.query("SELECT id,owner_id,restaurant_id,status FROM group_orders WHERE id=? AND campus_id=?"+(lock?" FOR UPDATE":""),(r,n)->
            new GroupRow(r.getObject("id",UUID.class),r.getObject("owner_id",UUID.class),r.getObject("restaurant_id",UUID.class),r.getString("status")),id,s.campus());
        if(rows.isEmpty()) throw problem(HttpStatus.NOT_FOUND,"Group not found.");
        if(!member(id,s.id())) throw problem(HttpStatus.FORBIDDEN,"Join this group first.");return rows.getFirst();
    }
    public Group group(String email,UUID id) { return group(student(email),id); }
    private Group group(Student s,UUID id) {
        GroupRow row=groupRow(s,id,false);
        var info=db.queryForMap("SELECT g.name,g.invite_code,g.destination,r.name AS restaurant FROM group_orders g JOIN demo_restaurants r ON r.id=g.restaurant_id WHERE g.id=?",id);
        var members=db.query("SELECT u.id,u.full_name FROM group_members m JOIN users u ON u.id=m.user_id WHERE m.group_id=? ORDER BY u.full_name",(r,n)->{
            UUID user=r.getObject("id",UUID.class);
            var lines=db.query("SELECT c.item_id,i.name,c.quantity,c.unit_price_inr FROM group_cart_items c JOIN demo_restaurant_items i ON i.id=c.item_id WHERE c.group_id=? AND c.user_id=? ORDER BY i.name",(v,k)->{
                BigDecimal price=v.getBigDecimal("unit_price_inr");int quantity=v.getInt("quantity");return new CartLine(v.getObject("item_id",UUID.class),v.getString("name"),quantity,price,price.multiply(BigDecimal.valueOf(quantity)));
            },id,user);
            return new Member(user,r.getString("full_name"),lines,lines.stream().map(CartLine::totalInr).reduce(ZERO,BigDecimal::add));
        },id);
        BigDecimal total=members.stream().map(Member::shareInr).reduce(ZERO,BigDecimal::add);
        return new Group(id,(String)info.get("name"),(String)info.get("invite_code"),(String)info.get("destination"),(String)info.get("restaurant"),row.status(),row.owner(),members,total,true);
    }
    @Transactional public Group cart(String email,UUID id,CartInput input) {
        Student s=student(email);GroupRow row=groupRow(s,id,true);
        if(!row.status().equals("OPEN")) throw problem(HttpStatus.CONFLICT,"This group is closed.");
        var prices=db.queryForList("SELECT price_inr FROM demo_restaurant_items WHERE id=? AND restaurant_id=?",BigDecimal.class,input.itemId(),row.restaurant());
        if(prices.isEmpty()) throw problem(HttpStatus.BAD_REQUEST,"Item is not in this group's restaurant.");
        db.update("DELETE FROM group_cart_items WHERE group_id=? AND user_id=? AND item_id=?",id,s.id(),input.itemId());
        if(input.quantity()>0) db.update("INSERT INTO group_cart_items(group_id,user_id,item_id,quantity,unit_price_inr) VALUES (?,?,?,?,?)",id,s.id(),input.itemId(),input.quantity(),prices.getFirst());
        return group(s,id);
    }
    @Transactional public Group checkout(String email,UUID id) {
        Student s=student(email);GroupRow row=groupRow(s,id,true);
        if(!row.owner().equals(s.id())) throw problem(HttpStatus.FORBIDDEN,"Only the group creator can check out.");
        if(row.status().equals("CHECKED_OUT")) return group(s,id);
        if(!row.status().equals("OPEN")) throw problem(HttpStatus.CONFLICT,"This group is closed.");
        Group group=group(s,id);if(group.totalInr().signum()==0) throw problem(HttpStatus.BAD_REQUEST,"Add items before simulated checkout.");
        db.update("UPDATE group_orders SET status='CHECKED_OUT',checked_out_at=CURRENT_TIMESTAMP WHERE id=?",id);
        for(Member m:group.members()) if(m.shareInr().signum()>0) {
            db.update("INSERT INTO food_transactions(id,user_id,group_id,amount_inr) VALUES (?,?,?,?)",UUID.randomUUID(),m.userId(),id,m.shareInr());
            UUID hostel=db.queryForObject("SELECT hostel_id FROM users WHERE id=?",UUID.class,m.userId());
            if(hostel!=null) db.update("INSERT INTO hostel_points(id,group_id,user_id,hostel_id,points) VALUES (?,?,?,?,10)",UUID.randomUUID(),id,m.userId(),hostel);
        }
        return group(s,id);
    }
    @Transactional public Group cancel(String email,UUID id) {
        Student s=student(email);GroupRow row=groupRow(s,id,true);
        if(!row.owner().equals(s.id())) throw problem(HttpStatus.FORBIDDEN,"Only the group creator can cancel.");
        if(!row.status().equals("OPEN")) throw problem(HttpStatus.CONFLICT,"This group is closed.");
        db.update("UPDATE group_orders SET status='CANCELLED' WHERE id=?",id);return group(s,id);
    }
    public Budget budget(String email,LocalDate date) {
        Student s=student(email);LocalDate first=month(date==null?today():date),next=first.plusMonths(1);
        BigDecimal effective=effectiveBudget(s,first);
        BigDecimal budget=effective==null?ZERO:effective;
        var transactions=db.query("SELECT t.id,t.group_id,g.name,t.amount_inr,t.created_at FROM food_transactions t JOIN group_orders g ON g.id=t.group_id WHERE t.user_id=? ORDER BY t.created_at DESC",(r,n)->
            new Spending(r.getObject("id",UUID.class),r.getObject("group_id",UUID.class),r.getString("name"),r.getBigDecimal("amount_inr"),r.getTimestamp("created_at").toInstant().toString()),s.id());
        BigDecimal spent=ZERO,day=ZERO,week=ZERO;LocalDate now=today(),weekStart=monday(now);
        for(Spending t:transactions) {
            LocalDate when=Instant.parse(t.createdAt()).atZone(CAMPUS_ZONE).toLocalDate();
            if(!when.isBefore(first)&&when.isBefore(next)) spent=spent.add(t.amountInr());
            if(when.equals(now)) day=day.add(t.amountInr());
            if(!when.isBefore(weekStart)&&when.isBefore(weekStart.plusDays(7))) week=week.add(t.amountInr());
        }
        return new Budget(first,budget,spent,budget.subtract(spent),day,week,transactions);
    }
    @Transactional public Budget setBudget(String email,BudgetInput input) {
        Student s=student(email);lockStudent(s.id());LocalDate first=month(today());
        if(db.update("UPDATE monthly_food_budgets SET amount_inr=? WHERE user_id=? AND month_start=?",input.amountInr(),s.id(),Date.valueOf(first))==0)
            db.update("INSERT INTO monthly_food_budgets(user_id,month_start,amount_inr) VALUES (?,?,?)",s.id(),Date.valueOf(first),input.amountInr());
        return budget(email,first);
    }
    public Wars wars(String email) {
        Student s=student(email);
        var raw=db.query("SELECT h.id,h.name,COALESCE(SUM(p.points),0) points FROM hostels h LEFT JOIN hostel_points p ON p.hostel_id=h.id WHERE h.campus_id=? AND h.active=TRUE GROUP BY h.id,h.name ORDER BY points DESC,h.name",(r,n)->
            new Leader(r.getObject("id",UUID.class),r.getString("name"),r.getInt("points"),0),s.campus());
        List<Leader> leaders=new ArrayList<>();int rank=0,previous=-1;for(Leader l:raw){if(l.points()!=previous){rank++;previous=l.points();}leaders.add(new Leader(l.hostelId(),l.hostelName(),l.points(),rank));}
        var history=db.query("SELECT p.group_id,g.name,p.points,p.created_at FROM hostel_points p JOIN group_orders g ON g.id=p.group_id WHERE p.user_id=? ORDER BY p.created_at DESC",(r,n)->
            new PointEvent(r.getObject("group_id",UUID.class),r.getString("name"),r.getInt("points"),r.getTimestamp("created_at").toInstant().toString()),s.id());
        int personal=history.stream().mapToInt(PointEvent::points).sum();int hostel=leaders.stream().filter(l->l.hostelId().equals(s.hostel())).mapToInt(Leader::points).sum();
        LocalDate start=monday(today());int progress=(int)history.stream().filter(p->{LocalDate d=Instant.parse(p.createdAt()).atZone(CAMPUS_ZONE).toLocalDate();return !d.isBefore(start)&&d.isBefore(start.plusDays(7));}).count();
        return new Wars(leaders,personal,hostel,progress,3,personal>0?List.of("First group meal"):List.of(),history,"Demo reward preview · no redemption");
    }
}
