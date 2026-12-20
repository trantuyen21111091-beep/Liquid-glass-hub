(function () {
  'use strict';

  // Muốn dùng logo riêng: bỏ file PNG vuông vào assets/icons/<key>.png
  // (ví dụ icons/facebook.png). Có file thì tự thay chữ cái bằng ảnh.
  var APPS = [
    { key: 'facebook', name: 'Facebook', tint: '76,139,245',  glyph: 'Fb', url: 'https://m.facebook.com/' },
    { key: 'youtube',  name: 'YouTube',  tint: '255,90,95',   glyph: 'Yt', url: 'https://m.youtube.com/' },
    { key: 'tiktok',   name: 'TikTok',   tint: '38,214,201',  glyph: 'Tk', url: 'https://www.tiktok.com/' },
    { key: 'chatgpt',  name: 'ChatGPT',  tint: '63,191,154',  glyph: 'Gp', url: 'https://chatgpt.com/' },
    { key: 'claude',   name: 'Claude',   tint: '224,138,94',  glyph: 'Cl', url: 'https://claude.ai/' }
  ];

  var grid = document.getElementById('grid');

  APPS.forEach(function (app, i) {
    var btn = document.createElement('button');
    btn.className = 'tile';
    btn.type = 'button';
    btn.style.setProperty('--i', i);
    btn.style.setProperty('--tint', app.tint);
    btn.setAttribute('aria-label', app.name);

    var orb = document.createElement('span');
    orb.className = 'orb';

    var glyph = document.createElement('span');
    glyph.className = 'glyph';
    glyph.textContent = app.glyph;
    orb.appendChild(glyph);

    var name = document.createElement('span');
    name.className = 'name';
    name.textContent = app.name;

    btn.appendChild(orb);
    btn.appendChild(name);
    grid.appendChild(btn);

    // thử nạp icon riêng nếu người dùng có bỏ file vào
    var probe = new Image();
    probe.onload = function () {
      glyph.style.display = 'none';
      probe.alt = '';
      orb.appendChild(probe);
    };
    probe.src = 'icons/' + app.key + '.png';

    btn.addEventListener('click', function () {
      btn.classList.add('launch');
      setTimeout(function () {
        if (window.LGHub && window.LGHub.open) {
          window.LGHub.open(app.key);
        } else {
          window.open(app.url, '_blank');
        }
      }, 140);
      setTimeout(function () { btn.classList.remove('launch'); }, 700);
    });
  });
})();
