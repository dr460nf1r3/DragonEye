---
title: Targets and rules
---

The targets are the addresses that Prometheus reads metrics from. The rules are the
expressions that Prometheus evaluates by itself, either to make alerts or to write
new metrics. Both lists come from the Prometheus of the active profile, and the app
can only read them. To change a target or a rule, edit the configuration of
Prometheus. To open one of the lists, use the menu at the end of the top bar of the
[query console](query-console.md).

The app loads a list when you open it. To load it again, pull it down. The app also
loads it when you come back after some seconds in another screen. It does not load
the list by itself while you look at it.

## Targets

The targets are sorted into scrape pools. A pool has the name of its scrape
configuration, and the line below the name says how many of its targets are up. The
pools with a target that is down come first, and also such a target in its pool.

![The targets of two scrape pools. The target web-2 is at the top, with the error of its last scrape](images/targets-and-rules/targets.png)

| Symbol       | State   | Meaning                                  |
| ------------ | ------- | ---------------------------------------- |
| Green circle | Up      | The last scrape succeeded                |
| Red diamond  | Down    | The last scrape failed. The row says why |
| Grey hexagon | Unknown | Prometheus did not scrape the target yet |

Each row also has the address, the time of the last scrape and how long the scrape
took. Tap a row to see the labels, the scrape interval and the complete error. A
second tap closes it.

Targets that the relabeling of Prometheus drops are not in the list.

## Rules

The rules are sorted into groups, in the order of Prometheus. Two files can have a
group with the same name, so the file is below the name of the group. The line below the
file says when Prometheus evaluated the group and how long this took. If the time is
longer than the interval of the group, Prometheus skips evaluations. Tap a rule to see
the interval.

An alerting rule is in one of these states:

| State    | Meaning                                                                            |
| -------- | ---------------------------------------------------------------------------------- |
| Firing   | At least one alert of the rule fires                                               |
| Pending  | The expression has a result, but not for as long as the pending period of the rule |
| Inactive | The expression has no result                                                       |

The red diamond of a rule that fires does not depend on the label `severity`, which
is next to the state. A recording rule writes its result as a new metric. It has no
state.

If Prometheus cannot evaluate a rule, the row has a red diamond, the text
_Evaluation failed_ and the error of Prometheus. Such a rule makes no new alerts, so
correct its expression.

![The rules of two groups, with one rule that fires, one that is pending, one that is inactive and one that Prometheus cannot evaluate](images/targets-and-rules/rules.png)

Tap a rule to see its expression, its last evaluation, its labels and annotations,
and all its alerts with their values. On a wide screen this opens next to the list.
The annotations of the rule are templates such as `{{ $labels.instance }}`.
Prometheus fills them in for each alert.

_Open in console_ opens the expression in the query console. _Show alerts_ opens the
alert list with the name and the labels of the rule as the filter. The button is
only there if the rule fires. Prometheus does not know the silences, so an alert
that is silenced also counts as firing here.

## Filter

The search finds a part of a text, and upper and lower case are the same. A label
has the form `name=value`, for example `job=node`.

| List    | The search looks at                               |
| ------- | ------------------------------------------------- |
| Targets | The pool, the address, the last error, the labels |
| Rules   | The name, the expression, the labels              |

Tap a state to see only its entries. If you choose several states, an entry can have
any of them. The search, the states, _Failed_ and the pools apply together. The
numbers count all entries, also those that the filter hides.

- _All pools_ opens a menu with the scrape pools. You can choose several ones.
- _Failed_ shows the rules that Prometheus cannot evaluate. Together with a state, it
  shows no recording rules, because they have no state.

If nothing matches, _Clear the filters_ shows the whole list again.

## Problems

If a refresh fails, the old list stays on the screen. The reason and the time of the
list are above it. The times in the rows, such as _12 seconds ago_, then count from
the time of the list and not from now.

If the app shows _No targets_ or _No rules_ although Prometheus has some, check the
Prometheus data source in the profile. It may belong to another Prometheus.
