# DailyGammon message keeper (userscript)

DailyGammon does not keep messages: a message is gone from the site once it has been
read. A message read in a desktop browser therefore never reaches a phone app that keeps
an archive. This userscript keeps a copy of each page that carries a message at the moment
the browser shows it, so the page can be imported into an app afterwards.

The script fetches nothing by itself and does not interpret the message. It stores the
page as the browser received it, and the importing app parses it with its own parser.

## Install

1. Install a userscript manager in the browser, such as Tampermonkey or Violentmonkey.
2. With Tampermonkey in Chrome and browsers built on it, right-click its icon, choose
   **Manage Extension** and turn on **Allow User Scripts**. The script does not run without it.
3. Open `dg-message-keeper.user.js` (the raw file) and let the manager install it.

After the first message, a box in the bottom right corner of DailyGammon pages shows how
many pages are kept.
**Review** lists the kept messages with their text, newest first. **Remove** takes one out, and
**Remove empty** takes out every page without message text.
**Download** saves them to `dg-pages-<date>.json`. **Clear** deletes the browser's copies;
use it after the file has been imported.

In DG Android, press **Import** on the Inbox tab and choose the file. A page imported
twice adds nothing the second time.

## Which pages are kept

- A match page with a chat form (`form[action*="/bg/move/"]`) whose `<pre>` block has at
  least one line not starting with `>`, read up to the first element inside the block.
- A queue page whose `<h3>` starts with `You have received the following`, except site
  announcements (`telegram`) and pages without message text (since version 2.1).

An identical page is kept once.

Since version 2 the script also keeps the messages you send. When a chat form
(`/bg/move/`) or a quick message form (`/bg/sendmsg/`) is submitted with text in it, the
page and the text are kept before the form leaves. The copy is written first and the
form is sent after it, so leaving the page cannot cut the write short. The message is kept
at the press of the button, because the browser has left the page before the site answers.

## File format

```json
{
  "format": "dailygammon.pages",
  "version": 2,
  "pages": [
    {
      "url": "http://dailygammon.com/bg/move/5292855/889",
      "capturedAtEpochMillis": 1765642000000,
      "html": "<!DOCTYPE html>\n<html>...</html>"
    },
    {
      "url": "http://dailygammon.com/bg/move/5292855/889",
      "capturedAtEpochMillis": 1765642060000,
      "html": "<!DOCTYPE html>\n<html>...</html>",
      "sent": { "action": "/bg/move/5292855/889", "text": "thanks, gg" }
    }
  ]
}
```

`sent` (version 2) marks a message you sent: `action` is the form's own address on the
page and `text` is what you wrote. The page is the one the form was sent from, so it tells
whom the message went to and which message on it was answered. A page with a message is
kept as the browser showed it, and again when you send a reply from it. DG Android finds
the answered message by its content (the sender and the text, or the match form and the
text), not by comparing the two copies, because the browser can serialize the same page
with a small difference in whitespace.
A version 1 reader that ignores `sent` would read such an entry as an ordinary page.

`html` is the browser's `document.documentElement.outerHTML`, already decoded from the
site's `windows-1252`. `capturedAtEpochMillis` is when the browser showed the page. The
format holds DailyGammon's own pages and nothing specific to DG Android, so any client
can read it with its own parser.
