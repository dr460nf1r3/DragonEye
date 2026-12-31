---
title: Translate the app
---

The texts of the phone app and of the watch app are translated on
[Hosted Weblate](https://hosted.weblate.org/projects/dragoneye/). You need an account
there, but no development environment. This documentation is only in English.

## Translate

Open the project, choose a language and then a component. A component is one file with
texts, for example `feature/alerts` for the alert list. If your language is not in the
list, use _Start new translation_ in the component.

A text can have placeholders such as `%1$s` or `%1$d`, which the app replaces with a name
or a number. Keep each of them. You can change their order, because the number before the
`$` says which value it is. In a plural, a form that is only for one number can leave the
number out.

Names such as Grafana, Prometheus and Alertmanager stay as they are. The buttons of the
app and of the watch have little space, so keep a short text short.

DragonEye shows the English text where a translation is missing. A new language is not in
the app until most of its texts are translated.

Weblate collects the translations for some days before it sends them to the repository.
They are in the next version of the app after that.
