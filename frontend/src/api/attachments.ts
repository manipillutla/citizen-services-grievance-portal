import { apiBlob,apiFetch } from './http'
import type { ComplaintView } from './workflow'
export interface Attachment {id:string;filename:string;mediaType:string;size:number;uploaderRole:string;cycle:number;uploadedAt:string;visibility?:'CITIZEN_VISIBLE'|'INTERNAL';context?:string;scanState?:string}
const endpoint=(id:string)=>'/api/v1/complaints/'+encodeURIComponent(id)+'/attachments'
export const listAttachments=(id:string,view:ComplaintView)=>apiFetch<Attachment[]>(endpoint(id)+'?view='+view)
export const uploadAttachment=(id:string,view:ComplaintView,file:File,key:string,visibility="CITIZEN_VISIBLE",context?:string)=>{
 const body=new FormData();body.append('file',file);body.append('visibility',visibility);if(context)body.append('context',context)
 return apiFetch<Attachment>(endpoint(id)+'?view='+view,{method:'POST',headers:{'Idempotency-Key':key},body})
}
export async function downloadAttachment(id:string,view:ComplaintView,item:Attachment){
 const blob=await apiBlob(endpoint(id)+'/'+encodeURIComponent(item.id)+'/download?view='+view)
 const url=URL.createObjectURL(blob)
 const a=document.createElement('a');a.href=url;a.download=item.filename;document.body.append(a);a.click();a.remove()
 setTimeout(()=>URL.revokeObjectURL(url),60000)
}
export function attachmentError(file:File):string|null{
 if(!file.size||file.size>5*1024*1024)return 'Choose a non-empty file at most 5 MB.'
 if(!/\.(jpe?g|png|pdf)$/i.test(file.name)||!['image/jpeg','image/png','application/pdf'].includes(file.type))return 'Use JPEG, PNG or PDF.'
 return null
}
