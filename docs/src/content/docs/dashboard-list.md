---
title: Dashboard lists
---

A dashboard list panel has links to other dashboards. A tap on an entry opens the dashboard in the app.

![A dashboard list panel in full screen with the starred dashboards, a hint in place of the recently viewed dashboards and the result of a search. The folder is below the title of each dashboard](images/dashboard-list/dashboard-list.png)

On the dashboard, the panel shows as many entries as it has space for, and the last line is the number of the others.
Tap the title to open the panel in full screen, which shows all entries.

The sections have the order of Grafana: the starred dashboards, the recently viewed ones and the result of the search.
If no section has a dashboard, the panel says _No dashboards_.

## Limits

- Grafana keeps the recently viewed dashboards in the browser and not on the server. The app shows a hint in place of
  this section.
- A dashboard from Grafana 9 or older can have a number for the folder of the search. The search of Grafana does not know
  this number, so the app shows a hint. To correct it, open the panel in Grafana, choose the folder again and save the
  dashboard.

## Options

The panel uses all options: the sections, the headings, the names of the folders, the number of dashboards for each
section, the text, the tags and the folder of the search, _Include current time range_ and _Include current template
variable values_. The text and the tags can contain variables.

If a panel does not include the time range, the dashboard opens with its own. You cannot star a dashboard in the panel.
Open the dashboard and use the star at the top of the screen.
