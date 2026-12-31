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

## Settings

Once the assistant is on, the same entry opens its settings.

![The settings of the assistant for a profile](images/assistant/settings.png)

- Tap the model to change the connection. The app checks the connection again before it stores
  the change. If other profiles use the same connection, the change applies to them too.
- _Turn off_ only applies to this profile. The connection stays on the phone.
- _Delete the connection_ also deletes the API key. The assistant is then off for each profile
  that uses this connection.

### Access

With _Read only_, which is the default, the assistant only reads. With _Suggest changes_ it can
also suggest a change, for example a silence. A suggestion changes nothing until you confirm
it. The access belongs to the profile, so you can use _Suggest changes_ for a test stack and
_Read only_ for all others.

### Chats

With _Keep chats_ the phone keeps the last 20 chats of the profile, encrypted. _Delete all
chats_ deletes them from the phone. The provider of the model can still have what you sent, see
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
