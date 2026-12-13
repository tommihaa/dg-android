# DailyGammon message keeper (userscript)

DailyGammon does not keep messages: a message is gone from the site once it has been
read. A message read in a desktop browser therefore never reaches a phone app that keeps
an archive. This userscript keeps a copy of each page that carries a message at the moment
the browser shows it, so the page can be imported into an app afterwards.

The script fetches nothing by itself and does not interpret the message. It stores the
page as the browser received it, and the importing app parses it with its own parser.

## Install

1. Install a userscript manager in the browser, such as Tampermonkey or Violentmonkey.
2. Open `dg-talteen.user.js` (the raw file) and let the manager install it.

A box in the bottom right corner of DailyGammon pages shows how many pages are kept.
**Download** saves them to `dg-pages-<date>.json`. **Clear** deletes the browser's copies;
use it after the file has been imported.

In DG Android, press **Import** on the Inbox tab and choose the file. A page imported
twice adds nothing the second time.

## Which pages are kept

- A match page with a chat form (`form[action*="/bg/move/"]`) whose `<pre>` block has at
  least one line not starting with `>`, read up to the first element inside the block.
- A queue page whose `<h3>` starts with `You have received the following`, except site
  announcements (`telegram`).

An identical page is kept once.

## File format

```json
{
  "format": "dailygammon.pages",
  "version": 1,
  "pages": [
    {
      "url": "http://dailygammon.com/bg/move/5292855/889",
      "capturedAtEpochMillis": 1765642000000,
      "html": "<!DOCTYPE html>\n<html>...</html>"
    }
  ]
}
```

`html` is the browser's `document.documentElement.outerHTML`, already decoded from the
site's `windows-1252`. `capturedAtEpochMillis` is when the browser showed the page. The
format holds DailyGammon's own pages and nothing specific to DG Android, so any client
can read it with its own parser.
