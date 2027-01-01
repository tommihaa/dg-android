// ==UserScript==
// @name         DailyGammon message keeper
// @namespace    https://github.com/tommihaa/dg-android
// @version      2.1
// @description  Keeps the DailyGammon pages that carry a message, and the messages you send, so they can be imported into DG Android.
// @match        http://dailygammon.com/bg/*
// @match        http://www.dailygammon.com/bg/*
// @match        https://dailygammon.com/bg/*
// @match        https://www.dailygammon.com/bg/*
// @grant        GM_getValue
// @grant        GM_setValue
// @grant        GM.setValue
// @run-at       document-end
// ==/UserScript==

// Selaimessa luetut viestit DG Androidin arkistoon (Tommin päätös 13.12.2026,
// docs/AVOIMET.md › Selaimessa luetut viestit arkistoon).
//
// Viesti katoaa sivustolta lukuhetkellä, joten sen voi ottaa talteen vain siellä missä se
// luetaan. Skripti tallentaa viestin kantavan sivun sellaisenaan sillä hetkellä kun selain
// näyttää sen. Se ei hae mitään itse eikä tulkitse viestiä: sovellus jäsentää sivun
// tuonnissa samoilla jäsentimillä kuin omat hakunsa (PageMessages.read). Siksi tunnistus
// tässä on vain portti, ja sen ehdot ovat samat kuin jäsentimissä (ChatParser, InboxParser).
//
// Tiedostomuoto on neutraali (CapturedPages.kt), jotta myös toinen asiakas voi lukea sen.
//
// Versio 2 (13.12.2026, Tommin tilaus): myös oma lähetetty viesti. Skripti ottaa sivun ja
// kirjoitetun tekstin talteen lähetysnapin painalluksella, koska selain poistuu sivulta heti
// sen jälkeen eikä tekstiä ole enää missään. Kirjoitus odotetaan loppuun ennen kuin lomake
// lähtee, jottei siirtyminen seuraavalle sivulle katkaise sitä.
//
// Versio 2.1 (1.1.2027, Tommin tilaus): Review näyttää tallessa olevat viestit ennen latausta,
// jottei sisällöttömiä viedä turhaan. Jonon sivu ilman viestin tekstiä ei enää tallennu, koska
// sovelluskaan ei lue siitä viestiä (PageMessages.read).

(function () {
  'use strict';

  var STORE = 'pages';
  var FORMAT = 'dailygammon.pages';
  var VERSION = 2;

  // Ottelun chat: lomake osoitteeseen /bg/move/ ja <pre>-lohkossa vähintään yksi rivi joka
  // ei ala lainausmerkillä. Lohko luetaan ensimmäiseen elementtiin asti, kuten
  // ChatParser.readThread, koska pikaviestisivulla lohko jää sulkematta.
  function incomingChat(doc) {
    if (!doc.querySelector('form[action*="/bg/move/"]')) return '';
    var pre = doc.querySelector('pre');
    if (!pre) return '';
    var raw = '';
    for (var i = 0; i < pre.childNodes.length; i++) {
      var node = pre.childNodes[i];
      if (node.nodeType === 1) break;
      if (node.nodeType === 3) raw += node.nodeValue;
    }
    return raw.split('\n').filter(function (line) {
      return line.trim() !== '' && line.charAt(0) !== '>';
    }).join('\n');
  }

  // Jonon viesti: otsikko "You have received the following ...". Sivuston ilmoitus
  // (telegram) jätetään pois, koska sovellus ei arkistoi ilmoituksia (päätös 16.8.2026).
  function inboxMessage(doc) {
    if (!/^You have received the following/i.test(heading(doc)) || /telegram/i.test(heading(doc))) return '';
    var pre = doc.querySelector('pre');
    if (!pre) return '';
    // Lohko loppuu vastauslomakkeeseen, kuten InboxParser.readBody.
    var raw = '';
    for (var i = 0; i < pre.childNodes.length; i++) {
      var node = pre.childNodes[i];
      if (/^(HR|FORM|INPUT|TEXTAREA)$/.test(node.nodeName)) break;
      if (node.nodeType === 1 || node.nodeType === 3) raw += node.textContent;
    }
    return raw.trim();
  }

  function heading(doc) {
    var h3 = doc.querySelector('h3');
    return h3 ? h3.textContent.replace(/\s+/g, ' ').trim() : '';
  }

  function load() {
    try {
      return JSON.parse(GM_getValue(STORE, '[]'));
    } catch (e) {
      return [];
    }
  }

  function save(pages) {
    GM_setValue(STORE, JSON.stringify(pages));
  }

  function keep() {
    if (!incomingChat(document) && !inboxMessage(document)) return false;
    var html = pageHtml();
    var pages = load();
    // Sama sivu kahdesti (esimerkiksi takaisin-napilla) tallennetaan kerran. Sovellus
    // tunnistaa saman viestin myös omalla avaimellaan, joten tämä vain pitää tiedoston pienenä.
    if (pages.some(function (p) { return p.html === html; })) return false;
    pages.push({ url: location.href, capturedAtEpochMillis: Date.now(), html: html });
    save(pages);
    return true;
  }

  // Sivu ilman skriptin omaa laatikkoa, koska laatikko ei ole sivuston sisältöä. Sama sivu
  // tallentuu silloin kerran, vaikka selain näyttäisi sen uudelleen.
  function pageHtml() {
    var copy = document.documentElement.cloneNode(true);
    var box = copy.querySelector('#dg-keeper');
    if (box) box.remove();
    return '<!DOCTYPE html>\n' + copy.outerHTML;
  }

  function saveAsync(pages) {
    if (typeof GM !== 'undefined' && GM.setValue) {
      return GM.setValue(STORE, JSON.stringify(pages));
    }
    save(pages);
    return Promise.resolve();
  }

  // Oma viesti: chat-lomake (/bg/move/) tai pikaviestilomake (/bg/sendmsg/), jossa on
  // tekstiä. Tyhjä kenttä on poistuminen ilman viestiä, kuten sovelluksessa.
  var resubmitting = false;
  function onSubmit(event) {
    if (resubmitting) return;
    var form = event.target;
    if (!form || form.tagName !== 'FORM') return;
    var action = form.getAttribute('action') || '';
    if (!/\/bg\/(move|sendmsg)\//.test(action)) return;
    var field = form.querySelector('textarea') || form.querySelector('input[type=text]');
    if (!field || field.value.trim() === '') return;

    event.preventDefault();
    var submitter = event.submitter;
    var pages = load();
    pages.push({
      url: location.href,
      capturedAtEpochMillis: Date.now(),
      html: pageHtml(),
      sent: { action: action, text: field.value }
    });
    function go() {
      resubmitting = true;
      if (form.requestSubmit) {
        form.requestSubmit(submitter && submitter.form === form ? submitter : undefined);
      } else {
        form.submit();
      }
    }
    // Epäonnistunut tallennus ei pidätä viestiä: lähetys on käyttäjän teko, kopio on lisä.
    saveAsync(pages).then(go, go);
  }

  function today() {
    var d = new Date();
    function two(n) { return (n < 10 ? '0' : '') + n; }
    return d.getFullYear() + '-' + two(d.getMonth() + 1) + '-' + two(d.getDate());
  }

  function download() {
    var file = { format: FORMAT, version: VERSION, pages: load() };
    var blob = new Blob([JSON.stringify(file, null, 1)], { type: 'application/json' });
    var a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'dg-pages-' + today() + '.json';
    document.body.appendChild(a);
    a.click();
    setTimeout(function () { URL.revokeObjectURL(a.href); a.remove(); }, 1000);
  }

  // Tallennettu säilyy kunnes käyttäjä tyhjentää sen, koska skripti ei tiedä onko tiedosto
  // jo tuotu. Saman tiedoston tuominen kahdesti ei tuplaa mitään.
  function clearAll(count) {
    if (!confirm('Delete the ' + count + ' kept pages from this browser? ' +
        'Import the downloaded file into DG Android first.')) return;
    save([]);
    render(false);
  }

  // Tallennettu viesti luettavana. Teksti menee sivulle aina textContentilla, koska se on
  // toisen pelaajan kirjoittamaa.
  function describe(page) {
    var doc = new DOMParser().parseFromString(page.html || '', 'text/html');
    // Jonon sivulla otsikossa on lähettäjän linkki, ottelun sivulla ottelun nimi.
    var link = /^You have received/i.test(heading(doc)) && doc.querySelector('h3 a[href*="/bg/user/"]');
    var name = link ? link.textContent.trim() : '';
    if (page.sent) {
      return { who: name ? 'You to ' + name : 'You, ' + heading(doc), text: (page.sent.text || '').trim() };
    }
    return { who: name ? 'From ' + name : heading(doc), text: incomingChat(doc) || inboxMessage(doc) };
  }

  // Poisto lukee tallennetut uudelleen, koska toinen välilehti on voinut lisätä viestin.
  function drop(gone) {
    save(load().filter(function (p) {
      return !gone.some(function (g) {
        return g.capturedAtEpochMillis === p.capturedAtEpochMillis && g.html === p.html &&
          !!g.sent === !!p.sent;
      });
    }));
    render(false);
    if (load().length) toggleReview();
  }

  function button(text, onClick) {
    var b = document.createElement('button');
    b.type = 'button';
    b.textContent = text;
    b.style.marginLeft = '4px';
    b.addEventListener('click', onClick);
    return b;
  }

  function toggleReview() {
    var box = document.getElementById('dg-keeper');
    var open = document.getElementById('dg-keeper-list');
    if (open) { open.remove(); return; }

    var list = document.createElement('div');
    list.id = 'dg-keeper-list';
    list.style.cssText = 'max-height:60vh;overflow:auto;width:420px;max-width:90vw;' +
      'margin-bottom:4px;border-bottom:1px solid #999;text-align:left;';
    var entries = load().map(function (page) { return { page: page, seen: describe(page) }; });
    var empty = entries.filter(function (e) { return !e.seen.text; });
    if (empty.length) {
      var top = document.createElement('div');
      top.style.padding = '4px 0';
      top.textContent = 'Without message text: ' + empty.length + ' ';
      top.appendChild(button('Remove empty', function () {
        drop(empty.map(function (e) { return e.page; }));
      }));
      list.appendChild(top);
    }
    entries.reverse().forEach(function (entry) {
      var row = document.createElement('div');
      row.style.cssText = 'padding:4px 0;border-top:1px solid #ddd;';
      var head = document.createElement('div');
      head.style.color = '#555';
      head.textContent = new Date(entry.page.capturedAtEpochMillis).toLocaleString() + ' ' +
        entry.seen.who + ' ';
      head.appendChild(button('Remove', function () {
        // Viestiä ei saa sivustolta takaisin, joten vain tyhjän poisto menee kysymättä.
        if (entry.seen.text && !confirm('Remove this message? DailyGammon no longer has it.')) return;
        drop([entry.page]);
      }));
      row.appendChild(head);
      var body = document.createElement('div');
      body.style.cssText = 'white-space:pre-wrap;overflow-wrap:anywhere;';
      body.textContent = entry.seen.text || 'No message text';
      if (!entry.seen.text) body.style.color = '#a00';
      row.appendChild(body);
      list.appendChild(row);
    });
    box.insertBefore(list, box.firstChild);
  }

  function render(justKept) {
    var old = document.getElementById('dg-keeper');
    if (old) old.remove();
    var count = load().length;
    if (count === 0) return;

    var box = document.createElement('div');
    box.id = 'dg-keeper';
    box.style.cssText = 'position:fixed;right:8px;bottom:8px;z-index:9999;' +
      'background:#ffffe0;border:1px solid #999;padding:4px 8px;' +
      'font:12px sans-serif;color:#000;';

    var label = document.createElement('span');
    label.textContent = (justKept ? 'Message kept. ' : '') +
      'Pages for DG Android: ' + count + ' ';
    box.appendChild(label);

    var review = document.createElement('button');
    review.textContent = 'Review';
    review.style.marginRight = '4px';
    review.addEventListener('click', toggleReview);
    box.appendChild(review);

    var get = document.createElement('button');
    get.textContent = 'Download';
    get.addEventListener('click', download);
    box.appendChild(get);

    var del = document.createElement('button');
    del.textContent = 'Clear';
    del.style.marginLeft = '4px';
    del.addEventListener('click', function () { clearAll(count); });
    box.appendChild(del);

    document.body.appendChild(box);
  }

  document.addEventListener('submit', onSubmit, true);
  render(keep());
})();
