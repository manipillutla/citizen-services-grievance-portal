import {useCallback} from 'react'
import {apiFetch} from '../../api/http'
import {useLoad} from '../../forms/useLoad'
import type {ComplaintView} from '../../api/workflow'
import {dateLabel} from './ComplaintQueuePage'
type Schedule={reminderAt:string;closeAt:string;remindedAt?:string;enabled:boolean}
export default function ClosurePanel({id,view}:{id:string;view:ComplaintView}){
 const loader=useCallback(()=>apiFetch<Schedule|undefined>('/api/v1/complaints/'+id+'/closure-schedule?view='+view),[id,view])
 const {state}=useLoad(loader)
 if(state.status==='loading')return <p role="status" className="muted">Checking automatic closure schedule…</p>
 if(state.status==='error')return <p className="muted">Automatic closure schedule could not be loaded. Refresh before relying on a date.</p>
 if(!state.data)return <p className="muted">This resolution is not scheduled for automatic closure.</p>
 return <div className="banner"><b>{state.data.enabled?'Automatic closure review period':'Automatic closure is paused'}</b><p>Reminder: {dateLabel(state.data.reminderAt)}. Earliest closure: {dateLabel(state.data.closeAt)}. Closure follows an in-app reminder and at least two days to review it. Confirm resolution or reopen if eligible.</p></div>
}
