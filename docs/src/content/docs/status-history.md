---
title: State timeline and status history
---

Both panels have a row for each series, and the colour of a row shows its state over
time. A state timeline joins equal values to one bar. A status history has a block for
each sample, so you can also see how often a value was measured.

![A status history with a row for each of three services, and red and orange blocks where a probe failed or was slow](images/status-history/dashboard.png)

A state has a mark and a text next to its colour if there is enough space. If the blocks are too
narrow for a mark, neighbouring blocks with the same problem have one mark together. Blocks that are
OK have none. In full screen, tap a block, and the chart shows the state of all rows at that time as
text. A list below the rows has the meaning of each mark and colour, also if the legend is off in Grafana.

![A status history in full screen, with the time at the top and the last state of each service below the chart](images/status-history/full-screen.png)

See [Full-screen panel](dashboards.md#full-screen-panel) for the gestures and the keys.

## Number of samples

The app asks for at most one sample per 8 dp of the screen, which is about 40 samples
on a phone. A block then covers a longer time than in the browser. To get shorter blocks,
turn the phone, or zoom in.

Some data sources send more samples than the app asks for. If a block would be narrower
than 2 dp, the panel shows the number of samples instead of the chart. In full screen,
zoom in until the blocks fit. Otherwise, set a longer _Min interval_ in the query options
of the panel in Grafana.

## Pages

The dashboard only shows whole rows. If some have no space or are on another page of
Grafana (_Page size_), the last line has their number and the mark of the worst state in them. Open
the panel in full screen to see all rows. There, the rows scroll if they do not fit.

## Options

The following options work in both panels: _Show values_, row height, line width, fill
opacity, page size, legend, thresholds, value mappings, continuous colour schemes, and an
axis with the placement _Hidden_. The state timeline also has _Merge equal consecutive
values_, _Align values_, _Connect null values_ and _Disconnect values_, and the status history has the
column width.

If the result of a state timeline has two time fields, the second one is the end of each state, as in
Grafana.

The following is ignored or different:

- The legend in a dashboard has at most 8 items.
- The legend shows the ranges of the thresholds only for numbers without value mappings.
  For other values it shows the states that occur. With a continuous colour scheme, there
  is no legend.
- If the line width is 0, the app makes a very pale fill stronger, so that a block is
  always visible.
- The legend is always below the rows. Its placement, its width and its mode are ignored.
- The width of the axis, the time zones of the panel, all options of the tooltip,
  actions and annotations are ignored.
