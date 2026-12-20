export const routes=['/','/login','/register','/dashboard','/mess-radar','/group-orders','/pocket-money','/mess-wars','/design'];
export const navItems=[['Dashboard','/dashboard'],['Mess Radar','/mess-radar'],['Group Orders','/group-orders'],['Pocket-Money','/pocket-money'],['Mess Wars','/mess-wars']];
export function activeNav(path){return navItems.find(([,href])=>href===path)?.[1]??null}
export function filterMenu(menu,day='All days',meal='All meals'){const cats=['Breakfast','Lunch','Snacks','Dinner'];return menu.slice(1).filter(row=>day==='All days'||row[0]===day).flatMap(row=>row.slice(1).map((item,i)=>({day:row[0],meal:cats[i],item})).filter(x=>meal==='All meals'||x.meal===meal))}
export function validGroup({name,location,deadline}){return Boolean(name?.trim().length>=3&&location?.trim().length>=3&&deadline)}
export function newGroup({name,place,location,deadline},now=Date.now()){return {name:name.trim(),place,count:1,deadline:new Date(deadline).toLocaleString('en-IN',{weekday:'short',hour:'numeric',minute:'2-digit'}),location,status:'Open',createdAt:now}}
export function budgetSummary(budget,spent){return {remaining:budget-spent,progress:budget>0?Math.min(100,spent/budget*100):0}}
export function chartData(period){const values=period==='Week'?[120,185,90,240,160,310,145]:[980,1250,840,1120];return values.map((amount,i)=>({day:period==='Week'?['Mon','Tue','Wed','Thu','Fri','Sat','Sun'][i]:`Week ${i+1}`,amount}))}
export function passwordsMatch(password,confirmation){return password.length>=8&&password===confirmation}
