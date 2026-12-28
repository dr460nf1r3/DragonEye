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

Texts that would be smaller than 8 sp on the screen are not drawn. In a canvas, a bar is
in the place of such a text. Zoom in to see the texts.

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

## Canvas

A canvas has fixed sizes for a desktop. The app gives the panel the size that it has in
Grafana in a window of 1600 pixels, and scales the whole picture to the screen. Nothing
moves to another place. Empty space around the elements is cut off.

![A canvas of a plant in a wide window, with a tank, a pump, servers and the connections between them](images/diagrams/canvas-wide.png)

On a phone, most canvas panels are too small to read their texts at first. The list has
all texts and values, and a tap on an entry shows the element in the picture.

![The list of a canvas with the level of each element](images/diagrams/canvas-list.png)

These elements are drawn: metric value, text, rectangle, ellipse, triangle, cloud,
parallelogram, server, icon and button. Connections have their colour, width, style,
corners and direction. A colour, a text or a width that comes from a field uses its last
value.

Some things are different from Grafana:

- A button has a lock and does nothing. Its action could send a request to any server.
- Images come only from the Grafana server itself. An image of another host is a frame
  with the name of the host, and the app does not ask that host. An image can have at
  most 4096 x 4096 pixels and 5 MB. An SVG file that is a background is also a frame.
- Drones and wind turbines are a frame with their value.
- The colours come from the theme of the app, so that texts can be read in a light and
  a dark theme.
- Nothing blinks or moves.
- Data links, actions, tooltips and the options _Pan and zoom_, _Zoom to content_ and
  _Inline editing_ are ignored.
