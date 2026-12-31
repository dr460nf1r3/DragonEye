---
title: Flame graphs and traces
---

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

With TalkBack, the actions of a row are its five widest calls. _Next calls_ goes to the
next five.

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

## Traces

The panel shows one trace as a list. Each row is a span, with its service, its operation
and its duration. The bar below shows when the span ran, and the whole width is the whole
trace. A span is below the one that called it.

![A purchase in five services. The payment has a mark for an error](images/diagrams/trace.png)

The rows move to the right for up to five levels. A deeper span shows the number of its
level instead. The arrow next to a span hides or shows the spans below it.

The search field finds a text in the operation, the service, the status, the attributes and
the events of a span. If you enter several words, the list shows each span that has one of
them. An ID is only found as a whole. The search also finds spans that are hidden.

Tap a span to see its attributes, its events and its status. An address in the attributes
is text, and the app does not open it.

![The details of the payment, with the status, the attributes and an event](images/diagrams/trace-details.png)

The app never stores a trace on the phone. Without a connection, the panel shows
_Not in the saved data_. In a panel of another type, for example a table, the app only
recognizes a trace if the data source marks it as a trace or if it has the field `spanID`.
If a query gives this field another name, the app stores the result as it does for other
panels.

A span has an error if its status code is 2, or if its attribute `error` is `true`. In the dashboard, the last
line has the number of the spans that have no space, and how many errors they have.

The app needs the fields `spanID` and `startTime`. If one of them is missing, the panel
shows its name. If a row has no ID, the panel shows _No data_. Only the first frame of the
result is used, as in Grafana.

The filters, the small graph above the spans and the links to logs, metrics and profiles are
left out. Grafana keeps the whole tree in a search and marks the spans that match, and the
app shows only these spans.
