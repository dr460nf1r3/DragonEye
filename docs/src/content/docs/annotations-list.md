---
title: Annotations lists
---

An annotations list panel has the annotations that Grafana stores, the newest first. A tap on an annotation opens its
time.

![An annotations list in full screen. Each entry has the text of the annotation, its time, its tags and its author](images/annotations-list/annotations-list.png)

On the dashboard, the panel shows as many annotations as it has space for, and the last line is the number of the
others. Tap the title to open the panel in full screen. If Grafana has no annotation for the options of the panel, the
panel says _No annotations found_.

## Open an annotation

If the annotation belongs to another dashboard, a tap opens this dashboard with the time range around the annotation. If
it belongs to the open dashboard or to no dashboard, the time range of the open dashboard changes. An annotation of a
panel in the open dashboard also opens this panel in full screen, unless the option _Link target_ is
_Dashboard_.

The time range starts 10 minutes before the annotation and ends 10 minutes after it. The options _Time before_
and _Time after_ of the panel can change this. If the app cannot read one of them, it uses 5 minutes.

To go back to the earlier time, tap the time range at the bottom of the dashboard and choose it again.

## Options

The panel uses all options: _Query filter_, _Time range_, _Tags_, _Limit_, _Show user_, _Show time_, _Show tags_,
_Link target_, _Time before_ and _Time after_. An annotation must have all of the tags, and a tag can contain variables.

## Limits

- A tap on a tag or on an author does not filter the list as it does in Grafana. Set the tags in the options of the
  panel instead.
- The panel has the login of the author and not the picture.
- The list has at most 1,000 annotations, also if the limit of the panel is higher.
- States of alerts are not in the list. Use an [alert list](alert-list.md) for them.
- The list is read again with each refresh of the dashboard. An annotation that you add in the app appears after the
  next refresh.
- If the dashboard is saved for [offline use](offline.md), the list is saved too, but without the authors.

See [annotations and alerts](dashboards.md#annotations-and-alerts) for the annotations on a chart.
