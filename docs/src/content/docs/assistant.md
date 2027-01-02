---
title: Assistant
---

The assistant uses an AI model to find the cause of a problem in your stack. You bring the
model: an account at Anthropic or OpenAI, or an own server with a compatible API. The app has
no model and no key of its own. Until you turn the assistant on for a profile, it is off and
the app sends nothing to a model server.

## Connect a model

Open the settings and tap _Assistant for_ with the name of the active profile.

![The settings with the entry of the assistant below the notifications](images/assistant/entry.png)

1. Select the API format, _Anthropic_ or _OpenAI_. A compatible server documents which of the
   two it has. For the OpenAI format, the app finds out by itself whether the server has
   `/v1/responses` or only `/v1/chat/completions`.
2. Enter the address of the server. It must start with `https://`. While the field is empty,
   the address of the provider is below it as a proposal. If the documentation of a server
   gives the address with `/v1` at the end, you can enter it with or without this part.
3. Enter the API key. Leave the field empty if the server needs none.
4. Enter the name of the model, or tap the arrow to choose it from the list of the server.
   Some servers have no list. In this case, type the name.
5. Tap _Check and turn on_. The app sends one short question that needs a tool, because the
   assistant can only read your stack with a model that uses tools. The question has no data
   of your stack. A provider can charge for it.

![The page Connect a model with the format, the address, the key and the model](images/assistant/setup.png)

If the check fails, the reason is above the button and nothing is stored. An example is
_This model cannot use tools_, which means that you need another model.

After the check, the app asks if it may send data to this server. The assistant is only on
after you tap _Turn on_.

If the phone already has a connection for another profile, it is at the top of the page. A tap
on it needs no new check and no key, and the app only asks for the permission to send data.

### Advanced settings

![The advanced settings with both switches on](images/assistant/advanced.png)

_Send the key as Authorization: Bearer_ is for gateways that expect this header with the
Anthropic format. With the OpenAI format, the key always goes into this header.

_Trust user certificates_ is for a server whose certificate comes from your own certificate
authority. The authority must be installed in Android.

## What leaves your stack

![The question before the app sends data to a server](images/assistant/warning.png)

The assistant sends your questions and everything that it reads for an answer to the model
server, which are alerts, metrics and log lines. A log line can contain names, addresses and
passwords. The app does not remove them, because it cannot find them reliably. If this data
must not leave your network, use a [model server of your own](#model-server-of-your-own).

The logins of your stack never go to the model server. The API key is encrypted on the phone,
and it only goes to the server for which you entered it. If you change the address to another
server, you have to enter the key again. The app does not follow a redirect to another
address.

## Ask a question

Once the assistant is on, each screen has its icon in the top bar. A tap opens the chat above the
screen. You can pull it to the full height. In a wide window, the chat is a pane at the side. The
icon is not there during the setup of a profile and while the app is locked.

![An empty chat with three questions and what the screen shows](images/assistant/chat.png)

An empty chat has three questions that fit the screen. Tap one, or type your own. The line above
the field shows the model, its server and the [access](#access).

The chip above the field is what the screen shows, for example _Alerts: 5 active_. It goes to the
model with your next question, so you can ask about "these alerts". Tap the X on the chip if you do
not want to send it.

While an answer runs, _Stop the answer_ takes the place of _Send_. The text that arrived before
stays in the chat. You can close the chat during an answer. It goes on until Android stops the app
in the background. In this case, _Try again_ repeats the last request.

### Check the answer

A model can be wrong. The line above an answer shows how many requests the assistant made to your
stack. Tap it to see each request with its query and the size of its result.

![The list of the requests above an answer](images/assistant/sources.png)

A tap on a request opens it in the query console, the logs or the alerts. The same is possible for a
query in the text of an answer with _Show query_ and _Show logs_. If a request failed, its reason is
in the list. The assistant reads with your login, so it cannot see what you cannot see in Grafana.

![An answer with a table and a query](images/assistant/answer.png)

The app does not load images in an answer. A link to a dashboard of the Grafana of the active profile
opens in the app. Each other link shows its whole address, and the browser only opens it after you
confirm.

### Limits

The assistant stops after 20 rounds of requests for one question. _Continue_ lets it go on.

The model only gets a part of a large result, and the result says so:

- One request for logs has at most 200 lines.
- One request for metrics has at most 20 series with 60 points each. The minimum, maximum, mean and
  last value of a series come with its points.
- A list or a table has at most 200 entries.
- Each result has at most 16,000 characters.

If a cause can be in the missing part, ask about a shorter period or fewer hosts.

The chat shows at most 2,000 lines, 600 table cells and 300 list items of one text. A line below the
table, the list or the text says how much is missing. _Copy the answer_ copies all of it.

### Confirm a suggestion

With the access _Suggest changes_ or _Free queries_, an answer can have suggestions. A suggestion is
a card with all values of the change.

![The suggestion of a silence with its matchers, duration and comment](images/assistant/suggestion.png)

- The filled button, for example _Create silence_, carries out the change. Nothing happens before
  this tap. A text such as "yes, do it" in the chat confirms nothing.
- _Change_ opens the usual form with the values of the card. Not every suggestion has a form.
- The X dismisses the suggestion.

The assistant can suggest an acknowledgement, a silence, an annotation, a star for a dashboard, a
saved query and a change of your notifications. After it found the cause of a problem, it can suggest an
[annotation with the cause](alert-investigation.md#note-the-cause-in-grafana). It cannot change logins, profiles, the app lock or
its own settings.

The change has your rights in Grafana. If you are a Viewer, Grafana refuses a silence, and the card
says that nothing was changed.

If a silence matches many alerts, the app asks a second time.

After 15 minutes the button is _Check again_. It changes nothing in your stack. For a silence or an
acknowledgement, the app counts the matching alerts again. For each other suggestion, it reads the
annotation, the dashboard, the saved query or the notification settings again and says so if somebody
changed them after the suggestion. You then have to confirm the suggestion.

_Undo_ takes a change back. A changed or deleted annotation has no _Undo_. If the connection breaks
during the change, the card shows _The result is not known_. Check the state in the app before you
repeat the change, because it can be saved.

### Kept chats

The menu of the chat has _New chat_, _Kept chats_ and the number of tokens that the chat used, if the
server sends it. The app shows no price.

![The list of the kept chats](images/assistant/kept.png)

A chat keeps its model and its instructions until its end. If you change them in the settings, the
change applies to the next chat. A lower access applies at once. If you change the server of the
connection, an old chat can only be read. Without a network you can also read the chats, but not ask
a question.

## Settings

Once the assistant is on, _Assistant for_ in the settings of the app opens its settings.

![The settings of the assistant for a profile](images/assistant/settings.png)

- Tap the model to change the connection. The app checks the connection again before it stores
  the change. If other profiles use the same connection, the change applies to them too. If you
  change the address to another server, the assistant is off for the other profiles until you
  turn it on again there.
- _Turn off_ only applies to this profile. The connection stays on the phone.
- _Delete the connection_ also deletes the API key. The assistant is then off for each profile
  that uses this connection.

### Access

With _Read only_, which is the default, the assistant only reads. With _Suggest changes_ it can
also suggest a change, for example a silence. A suggestion changes nothing until you confirm
it. The access belongs to the profile, so you can use _Suggest changes_ for a test stack and
_Read only_ for all others.

With _Free queries_ the assistant can also send its own queries to the data sources in Grafana,
for example SQL to a database. These queries run without a confirmation, so the app asks before
it turns this access on.

![The warning before free queries](images/assistant/free-queries.png)

The app cannot tell if a query only reads, and Grafana does not check it either. This depends on
the rights of the database user that is configured in the data source, also if you are only a
Viewer in Grafana. If this user may write, a log line that an attacker wrote can make the
assistant change or delete data. Use a database user that can only read for each data source.

The app only sends free queries to Prometheus, Loki, Tempo, Elasticsearch, OpenSearch, Graphite,
MySQL, PostgreSQL, Microsoft SQL Server and TestData. A query for another type can contain a web
address, or the app does not know the type. The query of Infinity is an example.

The access goes back to _Read only_ when the profile gets another connection or when you change
the server of its connection, and also when you turn the assistant off and on again.

### New alerts

The assistant can also investigate each new alert and add a verdict to its notification. See
[Investigation of new alerts](alert-investigation.md).

### Chats

With _Keep chats_ the phone keeps the last 20 chats of the profile, encrypted. _Delete all
chats_ deletes them from the phone. The chats also go when you sign out, when your session ends,
when you change the Grafana URL and when you delete the profile. The provider of the model can still have what you sent, see
its terms for how long.

## Instructions

The assistant gets the instructions at the start of each new chat. You can edit them, for
example to add facts that no metric has, such as which host is the primary database. The
instructions belong to the profile.

![The editor of the instructions with the rules of the app below it](images/assistant/instructions.png)

_Restore the default_ puts the text of the app back into the field, and _Save_ stores it. An
edited text does not change with an update of the app. The default can.

The rules below the buttons are always a part of the prompt and cannot be changed. They depend
on the access and on the services of the profile.

## Model server of your own

The app only connects over HTTPS. Ollama and similar servers listen on HTTP, so they need a
reverse proxy with TLS in front of them. For example, with Caddy and Ollama on the same host:

```text
models.home.example.org {
    reverse_proxy 127.0.0.1:11434 {
        header_up Host localhost:11434
    }
}
```

The `Host` header is necessary, because Ollama refuses a name that it does not know with the
status 403. With nginx, also set `proxy_buffering off`, otherwise the answer arrives late and
in large parts.

Select _OpenAI_ as the format and enter `https://models.home.example.org`. Use a model that
supports tools. Ollama has no API key, so everyone who can reach the address can use the
model. Keep the server in your network or your VPN, or let the proxy check a key.

If the name points to a private address, Caddy cannot get a certificate with an HTTP challenge.
Use the DNS challenge, or `tls internal` with the root certificate of Caddy installed on the
phone. The second way needs _Trust user certificates_ in the advanced settings.

Android asks for a permission before the app can connect to an address in the local network. The
app explains this before the check. Without the permission, the check can still work through a
VPN.
