# Flame graphs and traces

A flame graph shows where a program spends its time or its memory. A trace shows the
steps of one request through several services. Both come from the data source of the
panel. The app has no search for profiles or traces.

In a dashboard, the card shows the first rows that fit. Tap the card to open the panel in
full screen.

## Flame graph

Full screen has two views. On a phone, _Functions_ opens first, because most names do not
fit into a bar. On a wide screen, or if the option _Show flame graph only_ of the panel is
set, _Graph_ opens first. If TalkBack is on, _Functions_ always opens first.

![The functions of a shop, sorted by their own time, each with its own and its total time](images/diagrams/flame-graph-functions.png)

_Own_ is the time in the function itself. _Total_ also has the time in the functions that
it calls. The percentage is the share of the whole profile. You can sort the list, and the
search field finds a part of a name. Tap a function to open the graph at its longest call.

![The graph of the same profile. The selected call has a border, and a card shows its full name and its time](images/diagrams/flame-graph.png)

Each row of the graph is one level of calls, and the width of a bar is its share. Tap a bar
to see its full name and its values. _Focus_ gives the selected call the whole width, so
that the calls below it become wider. _Reset_ shows the whole profile again.

The colour of a bar is the one of its package, or it shows the value with _By value_. Bars
that are narrower than 1 dp become one grey bar. To see them, focus a call above them.

If the data has the fields `valueRight` and `selfRight`, the panel compares two profiles.
The list then has the values before and after with the change of the share, for example
`+8.3%`. In the graph, blue is a smaller share, red a larger one, and grey no change. A
function that is only in one of the profiles is _new_ or _removed_.

The app needs the fields `level`, `value`, `self` and `label`. If one of them is missing,
the panel shows its name. Only the first frame of the result is used, as in Grafana.

Some things are different from Grafana:

- The call tree and the sandwich view are left out.
- Grafana joins a chain of similar calls into one bar that you can open. The app shows each
  call.
- _Own_, _Total_ and _Change_ always start with the highest value, and _Name_ starts with A.
- The colours are blue and red for a comparison, and come from the theme of the app.
