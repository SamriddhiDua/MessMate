export const menuDays=['Monday','Tuesday','Wednesday','Thursday','Friday','Saturday','Sunday'];
export const mealTypes=['BREAKFAST','LUNCH','EVENING_SNACKS','DINNER'];
export function selectMeals(menu,day,meal){
  return (menu?.meals||[]).filter(item=>(day===0||item.dayOfWeek===day)&&(meal==='ALL'||item.mealType===meal));
}
export function validateMenuFiles(files,maxFiles=5,maxBytes=10485760){
  return files.length>0&&files.length<=maxFiles&&files.every(file=>['application/pdf','image/jpeg','image/png'].includes(file.type)&&file.size>0&&file.size<=maxBytes);
}
export function updatePreviewEntry(entries,index,field,value){
  return entries.map((entry,i)=>i===index?{...entry,[field]:value}:entry);
}
export function canConfirmPreview(entries){
  return entries.length>0&&entries.every(e=>Number.isInteger(e.dayOfWeek)&&e.dayOfWeek>=1&&e.dayOfWeek<=7&&mealTypes.includes(e.mealType)&&e.itemName?.trim()&&!e.uncertain);
}
export function uploadStatusMessage(upload){
  if(upload?.status==='FAILED')return `${upload.errorDetails||'Extraction failed.'} Enter or correct items manually.`;
  if(upload?.status==='CONFIRMED')return 'Confirmed private menu.';
  return upload?.status||'Loading upload.';
}
