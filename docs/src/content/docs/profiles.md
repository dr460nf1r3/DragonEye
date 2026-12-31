---
title: Profiles and login
---

A profile contains the address of one Grafana server, how you sign in to it, and
the data sources that the app uses. You can have several profiles, for example
one for each stack. The app shows the data of the active profile.

As long as there is no profile, the app starts with three pages: a welcome, the question if it
should [look for updates](install.md#let-the-app-look-for-updates), and the form for a new
profile. You can leave them with _Back_ and add the profile later with _Add profile_ in the
settings. If you have a backup of another phone, tap _Restore a backup_ on the first page instead.
See [Backup and restore](backup.md).

![The first page after the installation, with the buttons Get started and Restore a backup](images/profiles/welcome.png)

## Add a profile

Enter a name and the Grafana URL, choose a login method and tap _Save and sign
in_. If Grafana is below a path, include it in the Grafana URL, for example
`https://example.org/grafana`. The app only connects over HTTPS, and it adds
`https://` if you leave it out.

![The form for a new profile with OIDC, filled with a name, the issuer URL, the client ID and the Grafana URL](images/profiles/add-profile.png)

After the first login, the app reads the data sources of Grafana. It chooses the
default Prometheus, Alertmanager and Loki data source, or the first one of a type
if none is the default. To use another one, open the profile and select it. The
list only contains data sources that your Grafana account can read. The
Alertmanager and the Loki data source can also be _None_. Without a Loki data
source, the screen [_Logs_](logs.md) has no lines.

If you update the app from a version without a Loki data source, open the profile
while you are signed in. The app then chooses the Loki data source and does not
change the other ones. It does the same if you add Loki to Grafana later. If you
select _None_, the app does not choose one again.

![A profile that is signed in, with the choice of the Prometheus, the Alertmanager and the Loki data source](images/profiles/data-sources.png)

If you change the Grafana URL later, the app chooses the data sources again after
the next login, because another server has other data sources.

## Switch the profile

If you have two or more profiles, the list of the dashboards has a button with the name of the active profile, next to
the settings. Tap it and choose another profile. The second line of each entry says who is signed in.

![The list of the dashboards with the open menu of the profiles. Homelab is active, Work is signed in and Club is signed out](images/profiles/switch-profile.png)

The app then shows the dashboards of the other profile and [closes the open screens](#open-screens). The button does not
need a connection, so you can also leave a stack that does not answer. If you choose a profile that is signed out, tap
_Sign in_ on the next screen.

The list of the alerts has the same button. Its menu starts with _All profiles_, which shows the
[alerts of all profiles](alerts.md#alerts-of-all-profiles) in one list.

A long name is cut off in the button, but the menu shows more of it. You can also open a profile in the
settings and tap _Use this profile_.

## Login methods

It is recommended to use an OIDC provider, because the app then never sees your
password.

### OIDC provider

The login is in the browser, at the provider. The app stores the access token
and the refresh token encrypted on the phone. The refresh token is the only one
of them that is valid for a long time.

This method needs the most configuration on the server. The login follows the
OpenID Connect standard, so it works with a provider that supports the following:

- A public client, which has no client secret, with PKCE and the method `S256`.
- The redirect URI `org.dr460nf1r3.dragoneye:/oauth2redirect`, which has only one
  slash, or `org.dr460nf1r3.dragoneye://oauth2redirect`, which has two. Both
  flavors of the app use the same ones.
- Refresh tokens. Without them, you must sign in again each time the access token
  expires.

The app sends the access token to Grafana. During the login it also sends it to the user
info endpoint of the provider, which gives your name. This endpoint must be on the same
server as the issuer or as the token endpoint. Otherwise the app does not call it and only
uses the ID token. If the ID token has neither a user name nor an email address in this
case, the profile shows the ID of the user at the provider.

The app is tested with Authelia only.

If the flavors `full` and `foss` are both on the phone and the browser does not support
Auth Tab, Android asks which app should open the redirect. Choose the app in which you
started the login. The other app ignores the redirect, because it did not start this
login. If you chose the wrong app, start the login again.

Grafana must accept the token of the provider as a JWT. Enable `[auth.jwt]` in the
configuration of Grafana, set `header_name` to `Authorization`, and use
`expect_claims` to only accept tokens that are meant for Grafana. See the
[Grafana documentation](https://grafana.com/docs/grafana/latest/setup-grafana/configure-access/configure-authentication/jwt/)
for the other options.

In the profile, set the issuer URL to the address that the provider has in the
`issuer` field of its `/.well-known/openid-configuration`, and set the client ID.
Tap _Advanced_ if the provider needs one of these settings:

- _Scopes_ are what the app asks for. The default is
  `openid profile email groups offline_access`. The `openid` scope is required. A
  provider that does not know one of the others may refuse the login, so remove
  that scope in this case.
- _Redirect URI_ is the address that the provider opens after the login. By default
  it has one slash. If the provider does not accept it, as is the case with GitLab,
  choose the one with two slashes. The provider compares the complete address, so
  register exactly the one that is chosen in the profile.
- _Token for Grafana_ is the access token by default. Some providers give an
  access token that is not a JWT, and Grafana refuses it. Use the ID token for
  them.
- _More parameters of the login_ are added to the address of the login page. For
  example, some providers need `audience` to give an access token for Grafana.
  Parameters that the app sets itself, such as `state` or `redirect_uri`, are
  refused.

![The advanced settings of a profile, with the redirect URI for GitLab chosen](images/profiles/redirect-uri.png)

If you change one of these settings while you are signed in, the session ends and
you must sign in again.

### User and password

The app sends the user name and the password of a Grafana user with each request.
Grafana does not need any other configuration, unless basic authentication is
disabled in `[auth.basic]`.

The password is stored encrypted on the phone, because Grafana needs it with each
request. The app can do everything that the role of this user permits. If you
change the password in Grafana, the session ends and you must sign in again.

### Token of a service account

Create a service account in Grafana, add a token and paste it into the app. The
app stores the token encrypted on the phone and has the role of the service
account, which is the same for everyone who uses the token.

Changes that are made with the token have the name of the service account in
Grafana, not the name of a person. If you lose the phone, revoke the token in
Grafana. A token with an expiration date must be replaced when it expires.

## Relay

The relay is an optional service that keeps the history of the alerts, because
Alertmanager does not have one. The profile needs two values from the operator of
the relay:

- _Relay URL_ is the address of the relay. The app only connects over HTTPS. The
  relay needs another host or another port than Grafana, because the app
  otherwise cannot separate the two logins. A second path on the same address,
  for example `https://example.org/relay`, does not work.
- _Relay token_ is your own token from the operator of the relay. The field appears when
  you enter a relay URL. It is not the login of Grafana, and
  the app never sends the login of Grafana to the relay.

When you open the profile again, the text below the field has the name of the user to whom
the token belongs. If it says that the shared token is saved, all users of the relay have
the same token, and the operator can give you a token of your own.

![The relay URL and the empty field for the token, with the note that the token of the user anna is saved](images/profiles/relay.png)

When you save a new relay URL or a new token, the app asks the relay to whom the token
belongs. If this fails, or if there is no token, the profile is saved and the form stays open:

- If the relay refuses the token, the app deletes the token. Enter it again. The operator
  can also have removed your user or made a new token for you.
- If the relay does not answer, the token stays saved. Tap _Try again_. If the
  address is wrong, correct it and enter the token again.
- If the phone cannot save the token, or if the text cannot be a token, the text stays in the
  field, also when you rotate the phone. Free some space or correct the text, and save again.
  If you empty the field, the form says _Enter the token again_ and you cannot save, because
  the app does not use an older token without a question.
- _Continue anyway_ closes the form although the relay does not work. If the phone still has
  an older token for the same relay, the app uses that one.

The token is stored encrypted on the phone. The form does not show a saved token,
only the note that there is one. Leave the field empty to keep it. A new token
replaces the old one, which you need when the operator changes it. Before the app saves the
new token, it removes the phone from the relay with the old one and then registers again.

The token belongs to its relay URL. If you change the relay URL, the app deletes
the token and asks for the token of the new relay. If you empty the relay URL, the
app only deletes the token. A change of the relay URL also empties the field, so enter the
token after the address. The token is also deleted when you sign out or when a
change of the profile ends your session, so you must enter it again afterwards.

## Rules for silences

Each profile has two numbers for the [silences](silences.md) of its Alertmanager:

- _Acknowledgement_ is the time in minutes for which _Acknowledge_ silences an
  alert. The default is 30, and the longest time is 1440, which is one day.
- _Alerts without a question_ is the number of alerts that a silence can match before
  the app asks for a confirmation. The default is 10. With 0 the app asks for each
  silence that matches an alert.

If the [app lock](#app-lock) is on, you must unlock with your fingerprint, your face or
the screen lock of the phone to save a higher number of alerts. Otherwise somebody else
could turn off the question while the app is open.

## Feeds of news panels

A [news panel](news.md) loads its feed from a server that is not a part of your stack. The profile lists each server
that you permitted for such a feed. Tap the bin next to a server to take the permission back. The panel then asks again.
If you permitted no server, the list is not there. The list is empty again after you change the Grafana address of the
profile, because another Grafana has other dashboards.

## Sign out

_Sign out_ in the profile deletes the stored tokens or the password from the phone, and
also the token of the relay. With OIDC, the app also asks the provider to revoke the
refresh token, if the provider supports this. If the phone cannot read the login at this
moment, the app asks as soon as it can. It asks only once, so if the provider does not
answer, end the session there yourself. Sign-out does not change the password and
does not revoke the token of a service account in Grafana.

Sign-out also deletes what the app got from the server or wrote for this profile:

- the data for the use [without a connection](offline.md)
- the values of the [widgets](home-screen.md)
- the kept values of the [variables](variables.md#kept-values)
- the list of the [recent dashboards](dashboards.md#dashboard-list)
- the [query history](query-history.md), but not the saved queries

The [templates for silences](silences.md#templates) stay too. The app shows them again after you sign in
as the same user.

The app also removes the [notifications](notifications.md) of the profile that Android
still shows, and forgets which alerts it showed. It does the same if the session ends by itself, if you change the Grafana
URL or if you delete the profile. After the next login, alerts that still fire can thus
appear again.

If the phone cannot write the sign-out, for example because its storage is full, you are
signed out nevertheless. The app does not use the login any more, also not after a restart,
and deletes it from the phone as soon as it can. The same applies to a deleted profile: it is
gone from the list at once, and the app deletes the rest later. Until then the message _Some
data is still on this phone_ is above each screen. Free some space if the message stays.

![The message above a screen that some data is still on the phone](images/profiles/data-left.png)

If a change of a profile cannot be saved, the form shows _Not saved_ and the profile stays
as it was. You also stay signed in, and your input stays in the form for the next try.

Your settings for the notifications of the profile stay when you sign out, for example the
receivers, the matchers and the sound of its channels. They are only deleted with the
profile. The quiet hours apply to all profiles and always stay.

You are also signed out if you change the login method or one of its settings in
the profile. With a password or a token this also happens when you change the
Grafana URL, so that they are never sent to another server.

## Lost key

The app encrypts the logins and the data of your profiles with a key of the Android Keystore.
If the page of the profile shows _Key not found_, Android does not find this key. Restart the
phone first, because the key can come back. If the message is still there, nobody can read the
data again.

![The page of a profile with the message Key not found and the button Delete encrypted data](images/profiles/key-not-found.png)

_Delete encrypted data_ then makes a new key, after a confirmation. This deletes for all profiles:

- the logins and the tokens of the relays
- the [query history](query-history.md) and the saved queries
- the [templates for silences](silences.md#templates)
- the kept values of the [variables](variables.md#kept-values)
- the lists of the [recent dashboards](dashboards.md#dashboard-list)
- the data for the use [without a connection](offline.md)

Your profiles, the settings of the app and the settings for the notifications stay. Sign in
again in each profile, and enter the token of the relay again in the form of the profile. A
[backup](backup.md) also brings back the logins, the saved queries and the templates. If the key is there
again when you confirm, the app deletes nothing.

## Open screens

The app closes all open screens and shows the list of the dashboards if you do one of the
following:

- make another profile active
- sign out, or sign in as another user
- change the Grafana URL of the active profile, or delete this profile

The same happens if the session ends by itself. Texts that you typed and did not save,
filters and searches are gone then, so the next user of the phone does not see them.

If you open a notification or a widget without a session, its screen stays open while you
sign in. If another user than the last one signs in, the app closes it as well. The
[app lock](#app-lock) does not close any screen. The list with the
[alerts of all profiles](alerts.md#alerts-of-all-profiles) stays open when another profile becomes the active one.

## If the login fails

- _Login refused_ shows the error code of the OIDC provider. `access_denied`
  usually means that the provider does not permit your account to use the client.
  `invalid_scope` means that it does not know one of the scopes.
- _Login not accepted_ means that the answer in the browser belongs to an older
  login. Start the login again. While a login runs, the app ignores such an answer. If
  the profile still waits for the browser afterwards, tap _Open the browser again_.
- _The phone cannot read the login at the moment_ means that the Android Keystore, which
  has the key of the login, does not answer. You are not signed out. The app tries again
  every few seconds. If the message stays after a restart of the phone, open the settings of
  the app in Android, tap _Storage_ and _Clear storage_, and add your profiles again.
- _Key not found_ means that the Android Keystore has lost the key of the login. See
  [Lost key](#lost-key).
- _Wrong user name or password_ and _Token not accepted_ come from Grafana. The
  text fields are empty afterwards, because the app does not keep a password that
  it cannot use.

  ![A profile with empty fields for the user name and the password, and the message Wrong user name or password](images/profiles/wrong-password.png)

- After 5 wrong passwords, Grafana blocks the user for a time and also refuses the
  correct password. The app cannot see the difference, so it shows _Wrong user
  name or password_ in this case as well. If you are already signed in, the
  session ends. Wait some minutes before you sign in again.
- _Login page instead of data_ means that the reverse proxy sends the app to its
  own login page. Exclude Grafana from the forward authentication of the reverse
  proxy.
- With Authelia, the app can show _Server error_ with the status 500 instead of
  _Sign in_ after the session was ended on the server, because Authelia 4.39
  answers the old refresh token in this way. Sign out in the profile and sign in
  again.
- _No browser_ appears if no browser is installed or enabled.

## Your own certificate authority

By default the app only trusts the certificate authorities that are part of
Android. If your servers have certificates from your own certificate authority:

1. Install the certificate of the authority in the security settings of Android.
2. Enable _Trust user certificates_ in the profile.

The app then trusts every certificate authority that is installed on the phone,
not only yours. Each of them can read the connections of this profile, including
the password or the tokens. Android also does not check these connections for
certificate transparency. The switch only affects its own profile, and it does
not affect the browser.

## Server in the local network

Android 17 asks for a permission before an app can connect to an address in the
local network. These are the private IPv4 and IPv6 addresses, such as `192.168.1.10`
or `fd00::10`, the link-local ones, and names that end with `.local` or lead to such an
address. If you save a
profile with such an address, the app says which server needs the permission. Tap
_Continue_ and confirm the dialog of Android.

![The question of the app before Android asks for the access to the local network](images/profiles/local-network.png)

_Not now_ saves the profile without the permission, for example if you reach the server
through a VPN. If the app cannot connect later, it shows _Local network blocked_. Tap
_Allow access_ to get the dialog of Android again.

Android does not show the dialog again after you refused it two times. In this
case, tap _Open app settings_ and allow the local network there.

## App lock

Enable _App lock_ in the settings to protect the app with your fingerprint, your
face or the screen lock of the phone. The switch is only available if the phone
has a screen lock.

![The settings with two profiles and the switch App lock turned on](images/profiles/settings.png)

The app locks each time you leave it, also when you open a password manager or
the browser for a login. There is no grace period. While the app is locked, its
content is not shown in the recent apps. A text that you typed is kept, but a
password or a token is not. See [Widgets, tile and shortcuts](home-screen.md#app-lock)
for what the home screen shows.

To turn the app lock off, you must unlock with your fingerprint, your face or the screen
lock. If you close the prompt, the app lock stays on.

While the app lock is on, a silence or an acknowledgement of more than 10 alerts (or the
number in the [profile](#rules-for-silences)) needs another unlock, because somebody else could hold the phone while the app is open. See
[Silences](silences.md#save).

If you remove the screen lock of the phone, the app cannot be unlocked until you
set up a new one.
