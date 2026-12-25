/* Notification display only, no caching, push subscriptions or offline request interception. */
self.addEventListener('notificationclick', event => {
  event.notification.close()
  event.waitUntil(self.clients.matchAll({type:'window',includeUncontrolled:true}).then(async clients => {
    const current=clients.find(client=>new URL(client.url).origin===self.location.origin)
    if(current){await current.navigate('/notifications');return current.focus()}
    return self.clients.openWindow('/notifications')
  }))
})
