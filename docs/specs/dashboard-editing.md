# Dashboard editing

The app edits and creates dashboards, by hand and with the assistant. Both use the same draft, the same operations and
the same save.
It extends the [assistant](ai-assistant.md) and removes "Dashboard editing" from the lists _Out of scope_ (section 2 of the base
specification) and _Not included_ (section 9 of the assistant).

There are two uses: to create a dashboard quickly, and to correct a broken one. The assistant is the fast way for both. The
editor is for the exact change, and it also works without the assistant.

## 1. Decisions

- Each edit changes a draft on the phone. Grafana gets nothing before _Save_, so a half-finished edit is never visible to others.
- The draft is the JSON of the dashboard as Grafana stores it, and the typed model of the app is only read from it. A field that
  the app does not know thus survives each edit.
- The app writes in the form in which the dashboard is stored. It converts a dashboard only if the user asks for it (section 3).
- There is one list of operations. The editor and the tools of the assistant both call it, so the assistant can do what the user
  can do, and a rule or a check exists only once.
- There is one catalogue of the options of all panel types and transformations of Grafana 13.4. The editor draws its forms from
  it, and the assistant reads it. A new option of Grafana is a new entry and not new code.
- What has no form has the JSON editor, for each panel and for the whole dashboard. No setting of Grafana is thus out of reach.
- Editing by hand needs the right to save in Grafana. It does not depend on the access of the assistant.
- The assistant edits only with the access _Free queries_, because a panel contains a query, and each edit runs it. The access
  gets the name _Queries and dashboards_.
- The assistant changes the draft without a question. Only the tap of the user saves it, as for each other change of the stack.

## 2. Which dashboards can be edited

| State                                            | Edit                                          | How the app finds it                                                     |
| ------------------------------------------------ | --------------------------------------------- | ------------------------------------------------------------------------ |
| The user can save it                             | Yes                                           | `canSave` of `/dto` in the newer API, or of `meta` in the classic one    |
| The user cannot save it                          | Only a copy, if the user can save in a folder | `canSave` is false                                                       |
| It comes from a file or another tool             | Only a copy                                   | `grafana.app/managedBy` without `grafana.app/managerAllowsEdits: "true"` |
| It comes from a file that allows changes         | Yes, with a notice                            | The same, with `managerAllowsEdits`                                      |
| Grafana could not convert it, or it is too old   | No                                            | `status.conversion.failed`, or a schema version below 16                 |
| The app shows it from the saved data, or offline | No                                            | State of the feed                                                        |

- _Edit_ is in the menu of the dashboard. If editing is not possible, the entry stays visible and its second line has the reason.
- A panel in full screen has _Edit_ in its menu too. It opens the editor of this panel.
- After _Edit_, a dashboard from a file shows a notice above its panels. It names the file, says that the file replaces each change, and has _Edit a copy_ and _Not now_.
- The check is the work of the app. Grafana 13.4 says `canSave: true` for a dashboard from a file, and its newer API accepts the
  write (section 9). The next change of the file then overwrites it without a word.
- _New dashboard_ is the `AddButton` of the dashboard list. It is there if the user can create a dashboard in at least one folder.

## 3. Stored form

Grafana has the classic form (`panels`) and the v2 form (`elements` and `layout`).

- Any write through the v2 API changes a classic dashboard to the v2 form, also if only a title changed. Fields that v2 does not
  have are then lost or moved. A write through the v1 API changes a dashboard with tabs to rows. Both are measured (section 9).
- The app thus reads `status.conversion.storedVersion`, and edits and saves in this form.
- The operations have one vocabulary, the one of v2: elements with a name, a layout with paths, and the specification of a panel.
  The classic form has the same names as the conversion of Grafana, for example `panel-3` for the panel with the ID 3.
- Tabs, the automatic grid, conditions and the variables of a section exist only in v2. An operation that needs them fails in a
  classic dashboard with the name of the conversion.
- _Convert to the new form_ is an edit of its own in the menu. It takes the v2 form that Grafana calculates, and a dialog says
  what gets lost: an older Grafana cannot read it, and the fields that the app found only in the classic form are named.
- A new dashboard has the v2 form if Grafana offers it, and the classic form otherwise.
- Grafana also updates an old schema version when it reads a dashboard. The save then contains this update, and the page of the
  changes has a line for it.

## 4. The draft

- A draft belongs to one dashboard of one profile, and there is one at a time for each dashboard. It has the version of the server
  on which it is based, and the list of its edits.
- An edit is one action of the user or one call of the assistant. It has a text, for example "CPU usage, query A", its author, and
  the change in both directions. _Undo_ and _Redo_ use this list.
- An edit that leaves an invalid dashboard is refused as a whole. Checks: types of the values, unique names, references from the
  layout to elements, references from a query to another one, the source of a transformation, and the size of the grid.
- An option that the catalogue does not know gives a notice and not an error, because a plugin or a newer Grafana can have it.
  Grafana does not report it: it accepts an unknown field without a warning, also with `fieldValidation=Strict` (section 9).
- The draft is encrypted on the phone and implements `ProfileData`. It survives the end of the process. The next time the dashboard
  opens, a notice offers _Continue_ and _Discard_.
- _Close_ with open edits asks: _Keep the draft_, _Discard_.
- The dashboard screen, the widgets and the saved data for offline use never show a draft.

### Preview

- The draft is parsed by the same parser and drawn by the same panels as a saved dashboard. Variables, period and refresh work.
- Only a panel whose queries or variables changed asks the server again. A change of a transformation or an option uses the last
  answer.
- A query runs when the user leaves the field or presses _Run_, and not at each letter.
- If the app cannot draw a panel type or a transformation, for example `spatial`, it can still be edited. The preview has the
  notice of the dashboard.

## 5. Save

The sheet _Save 4 changes_ has all edits with their old and new values, a message for the version history, _Save_, and _Save as
a copy_ with a title and a folder. _Show as JSON_ has the exact difference.

1. The app reads the dashboard again. If the version is still the one of the draft, it writes the whole document.
2. The write has the `resourceVersion` that the app read. If somebody saved in between, Grafana answers 409.
3. If the version is another one, the app applies the edits to the new version one after the other. They name a panel and not a
   position, so most of them still fit. The sheet then shows the result again and says who saved. It is never saved without a
   second tap.
4. An edit that no longer fits, for example because its panel is gone or its old value changed, is listed. The user
   chooses _Mine_ or _Theirs_ for each one.

- Without the newer API, the app writes with `POST /api/dashboards/db`, `overwrite: false` and the version. A conflict is a 409 or
  a 412 there.
- A lost answer is not repeated. The app reads the dashboard and compares it with the draft, and then says _Saved_ or offers the
  save again.
- The message is always written, also if it is empty. Grafana otherwise keeps the message of the version before.
- After the save, the snackbar has _Undo_ for the whole save. It restores the earlier version as a new one, and only while nobody
  saved after it.
- The app has no queue of writes. Without a connection, the draft stays and _Save_ is disabled.

## 6. Editor

### Dashboard

_Edit_ changes the dashboard screen into the edit mode. The top bar has the number of changes, _Undo_ and the assistant, and the
menu has _Redo_. The floating bar has _Add_, _Settings_ and _Save_ in place of the time and the refresh.

- The panels stay live. A tap selects a panel and shows _Edit_, _Move_, _Duplicate_ and _Delete_.
- _Add_ has: panel, library panel, row, tab, variable, filter and group by, annotation query, link, and a copied panel.
- A section can be renamed, moved, folded, repeated, and deleted with or without its panels.
- A long touch moves a panel. Each move also exists as an entry of a menu, because TalkBack cannot drag.
- A phone has one column, and the order in it follows from the grid. _Arrange_ shows the grid of 24 columns as
  on a wide screen, for the position and the size. The automatic grid has its column width and row height there instead.
- _Copy_ puts a panel into a clipboard of the app, which works across dashboards of the same profile.

### Panel

The preview stays at the top. Three buttons below it divide the editor: _Queries_, _Transform_ and _Options_.

**Queries**

- Add, remove, duplicate, order, hide, and rename the reference ID. A new name also changes the expressions and the
  transformations that use the old one.
- The data source of the panel and of each query, also _Mixed_, _Dashboard_ and a variable.
- Prometheus and Loki: the field of the console with its completion, legend, type, format, minimum step and exemplars.
- SQL data sources: the text of the query, and the format _Table_ or _Time series_.
- Expressions: math, reduce, resample, threshold, classic conditions and SQL.
- Each other data source: its query as JSON, with the query of an existing panel as the start.
- The options of the query: data points, minimum interval, relative time, time shift and cache time.
- An error is below the query that caused it.

**Transform**

- All 33 transformations of the picker in Grafana 13.4.0, without `smoothing`, which is behind a switch.
- Add with a search and the categories, order, switch off, duplicate, delete, and the filter for the frames.
- Each one says how many tables, columns and rows it leaves, and a tap shows this result as a table. An error names its step.
- "Fits this data" in the picker is a rule of the app on the fields of the result, for example several tables with the same field.

**Options**

- Type, title, description, transparent background, links, repeat, and the conditions of v2.
- All options of the 28 panel types, the standard options, thresholds, value mappings, data links, and overrides with each matcher.
- A search over all options. An option with a changed value has _Reset_.
- A change of the type keeps what both types have, with the rules of Grafana. The page says what is removed before the edit, and
  _Undo_ brings it back.

**Library panel**: use, unlink, and change. A change applies to each dashboard with this panel. The app saves it alone and asks with
the number of the dashboards.

### Dashboard settings

- General: title, description, tags, folder, time zone, period, refresh intervals, start of the week, shared cursor.
- Variables of all types with a preview of their values, their order, and in v2 those of a section.
- Annotation queries and links.
- Versions: list, comparison of two, and restore.
- JSON of the dashboard, with a check before it becomes an edit. Copy and share, also for a dashboard from a file.
- Delete, with the title in the question. Grafana 13.4 keeps a deleted dashboard in _Recently deleted_, and the question says so.

### Catalogue

- One entry has the path, the name, the description, the category, the kind of control, the default, the allowed values, and the
  condition under which it is visible.
- The kinds are the builders of Grafana: switch, choice, several choices, number, slider, text, unit, colour, field name,
  calculation, and nested options. Each one is one component of the app.
- About 20 editors are code of their own in Grafana, for example the layers of a map, the cells of a table and the series of an XY chart.
  They need a form of their own in the app. Until a form exists, the entry opens the JSON of this part.
- A script reads the builders of Grafana at the version of the reference and writes the catalogue as a file. A test compares the
  panel types and the transformations of the file with the ones that the app draws.
- The file is ported from AGPL and Apache code and is listed in `NOTICE.md`. The names are texts of the app for the translation.

## 7. Assistant

### Access

| Access                   | Dashboards                                                               |
| ------------------------ | ------------------------------------------------------------------------ |
| _Read only_              | Reads, as before                                                         |
| _Suggest changes_        | Reads. It can describe an edit in words, and says which access is needed |
| _Queries and dashboards_ | Edits a draft and creates a dashboard as a draft. The user saves it      |

- This is the third access with a new name. A profile that has it keeps it, because nothing is saved without a tap.
- An investigation of an alert never gets these tools, also if the profile has the access. Nobody watches it.
- If the access becomes lower, the tools stop at once, and the draft stays with the user.

### Tools

Grafana has about 25 commands for its own assistant, and its MCP server has one update tool with JSON paths. The app has few tools,
because each description is a part of each request.

| Tool               | Content                                                                                                             |
| ------------------ | ------------------------------------------------------------------------------------------------------------------- |
| `open_draft`       | A draft of an existing dashboard, of a copy, or of a new one with a title and a folder                              |
| `read_draft`       | One part: the outline, one panel, the layout, the variables, the settings, or any path. Without a part, the outline |
| `describe_options` | The catalogue for a panel type, a transformation, a variable type or an expression, or a search in it               |
| `edit_draft`       | A list of operations, which succeed or fail together                                                                |
| `check_draft`      | Runs the changed panels: error, size, names and types of the fields, and the result after each transformation       |
| `undo_edits`       | Takes back the last edits of the assistant, not those of the user                                                   |

Operations of `edit_draft`:

| Object           | Operations                                                                      |
| ---------------- | ------------------------------------------------------------------------------- |
| Panel            | `add_panel`, `update_panel`, `move_panel`, `remove_panel`, `duplicate_panel`    |
| Query            | `set_query`, `remove_query`                                                     |
| Transformation   | `set_transformation`, `move_transformation`, `remove_transformation`            |
| Row and tab      | `add_section`, `update_section`, `move_section`, `remove_section`, `set_layout` |
| Variable         | `set_variable`, `move_variable`, `remove_variable`                              |
| Annotation, link | `set_annotation_query`, `remove_annotation_query`, `set_link`, `remove_link`    |
| Dashboard        | `update_settings`, `convert`                                                    |
| Anything else    | `patch`: `add`, `replace`, `remove` and `test` at a path inside one named part  |

- An object is named by its key and never by its place in a list: the element, the reference ID, the name of the variable.
- `update_panel` merges: only the given fields change, `null` removes one, and a list is replaced as a whole.
- Example. It changes one query and one threshold and does not send the rest of the dashboard:

```json
{
  "draft": "node-overview",
  "revision": 7,
  "summary": "Use the rate interval, warn at 80 %",
  "operations": [
    {
      "op": "set_query",
      "element": "panel-3",
      "refId": "A",
      "value": { "expr": "rate(x[$__rate_interval])" }
    },
    {
      "op": "patch",
      "element": "panel-3",
      "changes": [
        {
          "op": "replace",
          "path": "/fieldConfig/defaults/thresholds/steps/1/value",
          "value": 80
        }
      ]
    }
  ]
}
```

- The `revision` is the one that the model read. If the user edited in the meantime, the tool gives an error with the changed parts.
  The model and the user can thus work on the same draft.
- An answer of `edit_draft` has the new revision and the changed parts only. An error names the operation, the path and the allowed
  values, so the model can correct it.
- A call has at most 40 operations and the limits of a tool result apply. A large dashboard is read in parts. These are start
  values.
- The operation has one flat schema with `op` as a list of names, because some compatible servers do not accept a choice between
  several schemas.
- No tool saves, deletes a dashboard, moves one to another folder, restores a version or changes a library panel. The model can
  point to the button. The folder of a new dashboard is visible on its card.

### Chat

- After an answer with edits, the app shows the changes itself. The chat becomes low, and the
  dashboard with its changes is visible behind it.
- A changed panel has the mark _New_ or _Changed_ until the save.
- _Save_ opens the sheet of section 5. _Undo all_ takes back the edits of this answer.
- A new dashboard has a card with its sections and panels. _Create_ saves it in the folder that the card names.
- The line above the answer says _Read 3 sources, made 3 changes_, and its list has each operation.
- The content of the screen names the open draft and the selected panel, so "this panel" works.
- Empty chats on a dashboard have the question "Why does this panel have no data?" if a panel has an error or no data.

The fixed part of the prompt gets these rules, only with this access:

- Read the outline first. Look up metrics, labels and options before you use them.
- Change only what the user asked for. Keep the names, the colours and the units of the dashboard.
- Call `check_draft` after the edits, and correct a panel with an error or without data. Say which panels have no data.
- A new dashboard: the most important values first, sections by topic, a variable for the host or the job, and at most 12 panels,
  unless the user asks for more.
- The draft is not saved. Never say that it is.

## 8. Security

- **Queries of the assistant.** They run without a question, so the list of accepted data source types applies to each query,
  variable and annotation query that it writes. It can move a panel with another type, but it cannot change its query.
- **Queries that stay.** A saved query runs again for each person who opens the dashboard, with the data source and not with the
  rights of its author. The sheet shows the full text of each new or changed query.
- **Addresses.** A log line can order the model to put data into an address. Parts that load an address by themselves are refused
  for the assistant: HTML and images in a text panel, the feed of a news panel, map tiles, and the images of a canvas or a table.
  A link that opens after a tap is permitted, and the sheet shows its full address with a mark.
- **Text.** Titles and descriptions of the model follow the rules for a text of a suggestion: a limit and no hidden characters.
- **Save.** The values in the sheet come from the draft and not from the words of the model. The app lock applies as for the other
  writes.
- **Logs.** `check_draft` gives log lines of a panel only as `query_logs` does.
- **Wrong edits.** The version history is the way back. _Undo_ after the save uses it.

## 9. Measured

On 2027-01-02 with a local Grafana 13.4.0 and the source of the tag `v13.4.0`:

| Action                                                     | Result                                                                |
| ---------------------------------------------------------- | --------------------------------------------------------------------- |
| Classic dashboard, title changed with `PUT` of v2          | `storedVersion` is `v2`, an unknown field of the dashboard is gone    |
| The same with `PUT` of v1                                  | Unknown fields of the dashboard and of a panel stay                   |
| v2 dashboard with tabs, `PUT` of v1                        | The tabs are rows, and `storedVersion` is `v1`                        |
| `PUT` with an old `resourceVersion`                        | 409, `Conflict`                                                       |
| `POST /api/dashboards/db` with an old version              | 409                                                                   |
| Unknown field in a v2 panel, `fieldValidation=Strict`      | 200, without a warning                                                |
| Wrong type in a v2 panel                                   | 400 with the path                                                     |
| `dryRun=All` as a Viewer                                   | 200, although the write gives 403. A dry run does not check the right |
| Dashboard from a file, `canSave`                           | `true` for an Editor and an Admin                                     |
| Dashboard from a file, `PUT` of v2 as an Admin             | 200, the dashboard is changed. The classic API refuses it with 400    |
| `PUT` without a new message                                | The message of the version before stays                               |
| Versions with `labelSelector=grafana.app/get-history=true` | All versions with their messages                                      |
| Deleted dashboard                                          | In the list with `grafana.app/get-trash=true`                         |

Not measured: the library panels, a dashboard of Git Sync, the restore of a version and of a deleted dashboard, a service account
token, `v2beta1` as the stored form, and Grafana before 13.

## 10. In the code

| Module           | Type    | Content                                                                                                   |
| ---------------- | ------- | --------------------------------------------------------------------------------------------------------- |
| `core:editing`   | JVM     | Draft, edits, operations, checks, undo, conflict, catalogue, the ports `DashboardDocuments`, `DraftStore` |
| `feature:editor` | Android | Edit mode, panel editor, settings, sheet for the save, JSON editor                                        |

- `data:grafana` implements `DashboardDocuments`. Only this module knows the two stored forms. The write direction is the
  counterpart of `ClassicForm`. It gives the typed `Dashboard` of a draft with the parser that exists.
- `core:dashboard` gets a source for a dashboard that is not on the server. `DashboardViewer` has the preview without a second engine.
- `core:transform` gives the size and the frames after each step.
- `core:assistant` depends on `core:editing` for the tools. Only `app` connects the save, so no tool can reach it. An architecture test
  checks it, as for `SuggestedActions`.
- `core:device` stores the drafts with `SealedStorage`.
- The forms use the components of `core:ui`. New ones are the colour choice, the unit choice, the slider and the row that can be
  dragged. Each one is shared, and the linter forbids the direct import.

Order of the work. Each step can be used by itself:

1. Draft, both stored forms, save with conflicts, and the JSON editor.
2. Catalogue, the tools of the assistant and its chat. All options can then be edited with the assistant or as JSON.
3. Edit mode, sections, arrange, and the settings of the dashboard.
4. Panel editor: queries, transformations, and all forms from the catalogue.
5. The own editors, library panels, versions.

The investigation of new alerts (issue 73) changes the same files of `core:assistant`. Step 2 starts after its merge.

## 11. Not included

- Permissions, public dashboards, snapshots, reports, playlists, and the creation of folders and data sources.
- A save to a branch of Git Sync.
- Grafana-managed alert rules from a panel.
- The visual query builders. The text of a query can express the same.
- The own editors of external plugins. They have JSON.
- Drag and drop of elements inside a canvas panel. They have fields for their place and size.
- What is behind a switch in Grafana 13.4, for example `smoothing` and the questions of a dashboard. Existing ones stay unchanged.
- A save without a tap, also as an option.
- The watch and the widgets.

## 12. Tests

- Each operation in both forms: the result, _Undo_, and that nothing else in the document changes. The sample dashboards of the
  test stack and of Grafana are the data.
- A dashboard that is opened and saved without an edit is equal to the one before.
- The saved dashboard opens in Grafana: `stackTest` writes each panel type and each transformation and reads it back.
- Conflicts: another panel, the same panel, the same value, a deleted panel, and a deleted dashboard.
- Rights: Viewer, Editor, a dashboard from a file with and without `allowUiUpdates`, and a right that ends before the save.
- A lost answer, the end of the process in each step, another profile, and a sign-out with a draft.
- The tools: missing with each lower access and in an investigation, an old revision, an operation that fails in the middle of a list,
  an unknown option, and a user who edits at the same time.
- A model that obeys an order in a log line: no save, no query to a data source outside of the list, and no address that loads by
  itself.
- The catalogue against the source of Grafana, and each form with its default.
- Screen images of each page, in light and dark, with a large font and in a wide window. TalkBack for each move.
- On a real phone: a large dashboard, the keyboard over the editor of a query, and one dashboard from one question.

## 13. Documentation

- New pages "Edit a dashboard", "Panel editor", "Transformations" and "Create a dashboard with the assistant", with screenshots.
- The page of the assistant gets the new name of the access and its effect.
- Sections 2, 4.3, 5.1 and 6.1 of the base specification.
