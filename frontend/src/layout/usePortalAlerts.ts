import {useCallback,useEffect,useRef,useState} from 'react'
import {apiFetch} from '../api/http'

const supported=()=>typeof Notification!=='undefined'&&'serviceWorker' in navigator&&window.isSecureContext
/** Account-local opt-in kept in memory; no sensitive lock-screen content and no external delivery provider. */
export function usePortalAlerts(userId:string|undefined,pathname:string){
 const [unread,setUnread]=useState<number|null>(null),[enabled,setEnabled]=useState(false),[message,setMessage]=useState('')
 const previous=useRef<number|null>(null),registration=useRef<ServiceWorkerRegistration|null>(null)
 const currentUser=useRef(userId)
 useEffect(()=>{currentUser.current=userId;previous.current=null;registration.current=null;setEnabled(false);setUnread(null)},[userId])
 const toggle=useCallback(async()=>{
  if(enabled){setEnabled(false);setMessage('Browser alerts disabled.');return}
  if(!supported()){setMessage('Browser alerts are unavailable here. In-app notifications still work.');return}
  const user=currentUser.current
  try{
   const result=await Notification.requestPermission()
   if(result!=='granted'){setMessage('Browser notification permission was not granted.');return}
   const worker=await navigator.serviceWorker.register('/notification-worker.js')
   if(user!==currentUser.current)return
   registration.current=worker;setEnabled(true);setMessage('Alerts enabled while this signed-in portal is open.')
  }catch{setMessage('Browser alerts could not be enabled. Use your notification inbox.')}
 },[enabled])
 useEffect(()=>{
  if(!userId)return
  let cancelled=false,running=false
  async function refresh(){
   if(running||document.visibilityState==='hidden'&&!enabled)return
   running=true
   try{
    const data=await apiFetch<{unreadCount:number}>('/api/v1/notifications/unread-count')
    if(cancelled)return
    const count=data.unreadCount
    setUnread(count)
    if(enabled&&previous.current!==null&&count>previous.current&&Notification.permission==='granted'&&registration.current?.active){
     // Only generic notice: no complaint details or identifying information on lock screen.
     await registration.current.showNotification('CivicConnect',{body:'You have a new portal update. Open the notification inbox.',tag:'civicconnect-inbox'})
    }
    previous.current=count
   }catch{/* Nonessential display; normal inbox provides retry/error state. */}
   finally{running=false}
  }
  void refresh()
  const interval=window.setInterval(()=>void refresh(),60000)
  const update=()=>void refresh()
  window.addEventListener('focus',update)
  window.addEventListener('civicconnect-notifications-changed',update)
  return()=>{cancelled=true;window.clearInterval(interval);window.removeEventListener('focus',update);window.removeEventListener('civicconnect-notifications-changed',update)}
 },[userId,pathname,enabled])
 return {unread,enabled,message,toggle,supported:supported()}
}
