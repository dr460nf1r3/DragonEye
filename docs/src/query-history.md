# Query history and saved queries

The app keeps the queries that you run in the console, and the ones that you save
with a name. Each profile has its own queries, because another stack has other
metrics.

On a phone, the buttons _History_ and _Saved_ change between the two lists. If the
window is wide enough, the lists are next to each other.

![The history with five queries and the time of their last run](images/query-history/history.png)
![Four saved queries in the order of their names](images/query-history/saved.png)

Tap a query to open it in the console. It opens as the same kind of result, a table
or a graph. The lists do not store the period, so a query always opens with the
default period of one hour.

## History

The history has the last 100 queries, and the newest one is at the top. If you run a
query again, it moves to the top. The same expression as a table and as a graph is
two entries. A query is also in the history if it failed.

The time below the expression is the last time that you ran the query, in the time
zone of the phone.

## Saved queries

The saved queries are in the order of their names. To save a query, use the console.
If a list shows only the start of a long expression, open the query to see all of it.

## Deleting queries

To delete a query from one of the lists, swipe it to the left. In a language that is
written from right to left, swipe it to the right. With TalkBack, use the action
_Delete_ of the query.

_Undo_ in the message at the bottom puts the query back in its place. Queries that
you ran in the meantime stay. If you saved another query with the same name in the
meantime, the new one stays and the deleted one does not come back. After the
message is gone, or after you delete another query, you cannot take the deletion
back.

The bin in the top bar deletes the complete history of the profile. The app asks
first, because this has no undo. The saved queries stay.

If you sign out, delete the profile or change its Grafana address, its history and its
saved queries are deleted too. If the session ends without a sign-out, both lists stay
on the phone but look empty, and the app keeps no new query. They come back as soon as
the same user signs in. If another user signs in to the profile, the lists of the
first user are deleted.

## Limits

The queries are only on this phone. They are not in the Android backup, and Grafana
does not know them. If you reinstall the app, they are gone.
