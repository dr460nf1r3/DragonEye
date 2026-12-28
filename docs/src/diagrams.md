# Diagrams

A node graph shows things that depend on each other, for example services and their
requests. In a dashboard, the app draws the whole diagram in the card. A diagram has no
gestures there, because the page scrolls. Tap the card to open the diagram in full
screen.

## Move a diagram

In full screen, zoom with two fingers and move the diagram with one finger. A double
tap zooms in, and from the largest size it goes back to the whole diagram. _Show all_
does the same.

Tap an element to see all of its values in a card. Elements that have no connection to
it become pale. To close the card, tap a free place.

_List_ shows all elements with their values as text. Tap an entry to go to its place
in the diagram. If TalkBack is on, the list opens first, because the elements of a
diagram have no order that TalkBack could follow.

If a keyboard is connected, press the Tab key until the diagram is focused. The arrow
keys move it, plus and minus zoom, and Escape shows all of it.

Texts that would be smaller than 8 sp on the screen are not drawn. Zoom in to see them.

## Node graph

The app needs the same data as Grafana: a frame with the nodes, a frame with the edges,
or both. With only the edges, the app makes the nodes from them, and the values of a
node are the sums of the edges that lead to it.

![A node graph of a shop in full screen, with seven services, their requests and errors, and the edges between them](images/diagrams/node-graph.png)

These fields are used, and the case of their names has no meaning:

| Frame | Fields                                                                                                                                          |
| ----- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| Nodes | `id`, `title`, `subtitle`, `mainstat`, `secondarystat`, `arc__*`, `detail__*`, `color`, `icon`, `nodeRadius`, `highlighted`, `fixedX`, `fixedY` |
| Edges | `id`, `source`, `target`, `mainstat`, `secondarystat`, `detail__*`, `color`, `thickness`, `highlighted`, `strokeDasharray`                      |

The units of the values and the colours of the arcs can come from the options of the
panel, as in Grafana.

![The service checkout is selected. Its values are in a card below the graph, and only its neighbours keep their colours](images/diagrams/node-graph-details.png)

Some things are different from Grafana:

- The places of the nodes are different, because the app has its own layout. The edges
  go from top to bottom if the space is higher than wide, and otherwise from left to
  right. The layouts _Layered_ and _Force_ give the same picture. The layout _Grid_ and
  the fields `fixedX` and `fixedY` work as in Grafana.
- At most 200 nodes are drawn. If there are more, a notice above the graph says so. The
  app starts at the nodes that no edge leads to, and follows the edges from there. In
  Grafana, a click on a marker shows the other nodes, which the app does not have.
- An edge from a node to itself is a circle at the node. Grafana does not draw it.
- The option _Zoom mode_ is ignored, and so are data links and the sorting of the grid
  by a value.

If an edge refers to a node that is not in the data, or if a field is missing, the panel
shows a message in place of the graph.
