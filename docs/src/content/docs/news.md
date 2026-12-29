---
title: News
---

A news panel shows the entries of an RSS or Atom feed. The address of the feed is an option of the panel. If the option
is not set, the panel has the blog of Grafana, as in Grafana itself.

![A news panel in full screen. Each entry has a title, the date and the first lines of its text](images/news/news.png)

On the dashboard, the panel shows as many entries as it has space for, and the last line is the number of the others.
Tap the title to open the panel in full screen. A tap on an entry opens its page in the browser. If the page is a
dashboard of your Grafana, it opens in the app.

## Permission for the server

The server of a feed does not belong to your stack, and Grafana has no proxy for feeds. The app has to ask the server
directly, so the server sees the IP address of your phone. The app does this only after you permit it.

![A news panel that asks for the permission to load the feed of blog.example.org](images/news/permission.png)

Tap _Load feed_ to permit the server that the panel names. The permission is valid for this server in all dashboards of
the profile. To take it back, open the profile in the settings and tap the bin next to the server.

The panel shows the name of the server exactly as the address of the feed has it, with the port if this is not 443. A
server in your home network works in the same way. If the address of the feed has an IP address of a local network
instead of a name, the panel says so.

If the server redirects the app to another server, the panel asks again and names the other server.

The app never sends your login, a cookie or a user certificate to the server of a feed.

## Limits

- The address must start with `https://`.
- The feed can have at most 1 MB. The panel shows the first 100 entries.
- A feed with a document type (`<!DOCTYPE`) is refused, because such a feed can load other files.
- The text of an entry has no markup and at most 500 characters.
- The app asks a server again after 5 minutes at the earliest, also if the dashboard refreshes more often.
- If the panel says that a server did not send a feed, the address often leads to a page and not to the feed itself.

The option _Show image_ has no effect, because an image can be on yet another server.
