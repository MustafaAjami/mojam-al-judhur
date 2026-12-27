window.MojamEngine = (function () {
  const DIACRITICS = /[\u064B-\u065F\u0670\u0640]/g;
  const GUARDS = (
    'وصل وضع وجد وقف ولد وعد ورد وزن وثق وصف وهب وهي ولي ويل وين وجه ' +
    'أخذ أكل أمر أسر أشر أصل أمن أنس أنف يقظ يئس يقن يقو يقى يبس يسر سلم ' +
    'شهد نظم قلم درس نصر كلم ظهر سمع لعب جلس شرب جاء ذهب حضر سافر صنع ' +
    'بنى زرع نظر فهم ذكر حفظ عرف باع غفر بدأ سأل رأى حبب كبر صغر جمل حسن ' +
    'نور ظلم عدل صدق كذب خوف دعا رمى جرى شكر صبر غضب فرح حزن بكى ضحك صلح فسد عون حرك كسر طلق بسم'
  ).split(/\s+/).filter(Boolean);

  const SUFFIX_TOKENS = [
    ['هما','ضمير المثنى'],['كما','ضمير المخاطب المثنى'],['تما','علامة الفعل المثنى'],
    ['هن','ضمير الإناث'],['هم','ضمير الذكور'],['ها','ضمير المفردة المؤنثة'],
    ['كم','ضمير المخاطبين'],['كن','ضمير المخاطبات'],['نا','ضمير المتكلمين'],
    ['ني','ياء المتكلم مع نون الوقاية'],['تم','علامة الفعل الماضي'],['تن','علامة الفعل'],
    ['توا','علامة الفعل'],['ون','واو الجماعة / جمع المذكر'],['ين','ياء المخاطبة / جمع المذكر'],
    ['وا','واو الجماعة'],['ان','ألف الاثنين / مثنى'],['ات','جمع المؤنث السالم'],
    ['ه','ضمير الغائب / تاء مربوطة'],['ك','ضمير المخاطب'],['ي','ياء المتكلم'],
    ['ت','تاء الفاعل / التأنيث'],['ن','نون النسوة / نون الوقاية'],['ا','ألف الاثنين أو الإطلاق']
  ];

  const TEMPLATES = [
    ['فَعَلَ',['F','A','L'],10],['فَعْلَلَ (رباعي)',['F','A','L','D'],7],
    ['فَاعَلَ / فِعَال',['F','ا','A','L'],9],['أَفْعَلَ',['ا','F','A','L'],9],
    ['يَفْعَلُ (مضارع)',['ي','F','A','L'],9],['تَفْعَلُ (مضارع)',['ت','F','A','L'],8],
    ['أَفْعَلُ (مضارع المتكلم)',['ا','F','A','L'],8],['نَفْعَلُ (مضارع)',['ن','F','A','L'],8],
    ['تَفَعَّلَ',['ت','F','A','L'],8],['اِفْتَعَلَ',['ا','F','ت','A','L'],9],
    ['اِنْفَعَلَ',['ا','ن','F','A','L'],9],['تَفَاعَلَ',['ت','F','ا','A','L'],8],
    ['يَفْتَعِلُ',['ي','F','ت','A','L'],8],['يَتَفَاعَلُ',['ي','ت','F','ا','A','L'],8],
    ['يَنْفَعِلُ',['ي','ن','F','A','L'],8],['يُفَاعِلُ',['ي','F','ا','A','L'],8],
    ['اِسْتَفْعَلَ',['ا','س','ت','F','A','L'],9],['يَسْتَفْعِلُ',['ي','س','ت','F','A','L'],8],
    ['اِسْتِفْعَال',['ا','س','ت','F','A','ا','L'],8],['اِفْتِعَال',['ا','F','ت','A','ا','L'],8],
    ['اِنْفِعَال',['ا','ن','F','A','ا','L'],8],['إِفْعَال',['ا','F','A','ا','L'],8],
    ['تَفْعِيل',['ت','F','A','ي','L'],7],['مُفَاعَلَة / مُفَاعَل',['م','F','ا','A','L'],7],
    ['مَفْعُول',['م','F','A','و','L'],8],['مَفْعَل / مُفَعِّل',['م','F','A','L'],8],
    ['مَفْعَلَة',['م','F','A','L','ه'],7],['مَفَاعِل',['م','F','ا','A','L'],6],
    ['مَفَاعِيل',['م','F','ا','A','ي','L'],6],['فَعِيل',['F','A','ي','L'],7],
    ['فَعُول',['F','A','و','L'],6],['فَعَّال',['F','A','ا','L'],7],
    ['فَعَّالَة / فَعَالَة',['F','A','ا','L','ه'],6],['فَعْلَة / فَعَلَة',['F','A','L','ه'],6],
    ['فَاعِلَة',['F','ا','A','L','ه'],6],['فَعَائِل',['F','A','ا','A','L'],4],
    ['مُسْتَفْعِل / مُسْتَفْعَل',['م','س','ت','F','A','L'],7],['مُنْفَعِل',['م','ن','F','A','L'],8],
    ['مُتَفَعِّل',['م','ت','F','A','L'],7],['مُفْتَعِل',['م','F','ت','A','L'],7],
    ['مُتَفَاعِل',['م','ت','F','ا','A','L'],7],['تَفْعَلُل (رباعي مزيد)',['ت','F','A','L','D'],6],
    ['اِفْعَلَلَّ (رباعي مزيد)',['ا','F','A','L','D'],6],['يَفْعَلِلُ (رباعي مضارع)',['ي','F','A','L','D'],7],
    ['فَعْلَلَة (مصدر رباعي)',['F','A','L','D','ه'],5],['مَفْعَلَل (اسم رباعي)',['م','F','A','L','D'],5],
    ['اِفْعِلَالّ (رباعي)',['ا','F','A','L','ا','D'],5],['فَعْلَان',['F','A','L','ا','ن'],3],
    ['خُمَاسِي مُجَرَّد',['F','A','L','D','O'],3],['أَفْعَلَلَ (خماسي مزيد)',['ا','F','A','L','D','O'],2]
  ];

  const EXAMPLES = ['يكتبون','استغفار','المكتبات','معلمون','اتّصل','مستغفرون','مدارس','يقول','منتظم','متعاون','قراءة','وسيكتبون'];
  const PATTERNS = [
    { name: 'فَعَلَ / فَعِلَ / فَعُلَ', desc: 'الفعل الثلاثي المجرّد — أصل الاشتقاق', examples: ['كَتَبَ','عَلِمَ','حَسُنَ'] },
    { name: 'فَاعَلَ / مُفَاعَلَة', desc: 'المشاركة والمفاعلة بين طرفين', examples: ['سَافَرَ','مُراجَعة','مُعَامَلة'] },
    { name: 'أَفْعَلَ / إِفْعَال', desc: 'التعدية والدخول في الشيء', examples: ['إصلاح','إيقاف','إكرام'] },
    { name: 'تَفَعَّلَ / تَفْعِيل', desc: 'المطاوعة والتدرّج والتكثير', examples: ['تَعليم','تنظيم','تذكير'] },
    { name: 'اِفْتَعَلَ / اِفْتِعَال', desc: 'الاتخاذ والمطاوعة والاجتهاد', examples: ['اتّصل','انتظام','اجتماع'] },
    { name: 'اِنْفَعَلَ / اِنْفِعَال', desc: 'المطاوعة والانقياد للفعل', examples: ['انفتاح','انطلاق','انكسار'] },
    { name: 'تَفَاعَلَ / مُتَفَاعِل', desc: 'المشاركة والتظاهر والتدرّج', examples: ['متعاون','تلاعب','تعامل'] },
    { name: 'اِسْتَفْعَلَ / اِسْتِفْعَال', desc: 'الطلب والصيرورة والاعتقاد', examples: ['استغفار','مستغفرون','استحياء'] },
    { name: 'فَاعِل / مَفْعُول', desc: 'اسم الفاعل واسم المفعول من الثلاثي', examples: ['كاتب','مكتوب','مفهوم'] },
    { name: 'مَفْعَل / مَفْعَلَة / مَفَاعِل', desc: 'اسم المكان والزمان وجموع التكسير', examples: ['مدرسة','مدارس','المكتبات'] }
  ];

  function normalize(s) {
    if (!s) return '';
    return String(s).replace(DIACRITICS, '')
      .replace(/[إأآٱ]/g, 'ا').replace(/ؤ/g, 'و').replace(/[ئى]/g, 'ي').replace(/ة/g, 'ه').replace(/\s+/g, '');
  }
  function spaced(s) { return Array.from(s).join(' '); }
  function classify(rootText) {
    const norm = normalize(rootText);
    if (norm.length < 3) return [];
    const tags = [];
    const first = norm[0], mid = norm[1], last = norm[norm.length - 1];
    tags.push(norm.length === 3 ? 'ثلاثي' : norm.length === 4 ? 'رباعي' : 'خماسي');
    if (first === 'و' || first === 'ي') tags.push(first === 'و' ? 'مثال (واوي)' : 'مثال (يائي)');
    if ('ويا'.includes(mid)) tags.push('أجوف (' + (mid === 'ا' ? 'ألفي' : mid === 'و' ? 'واوي' : 'يائي') + ')');
    if ('ويا'.includes(last)) tags.push('ناقص');
    if (norm[norm.length - 1] === norm[norm.length - 2]) tags.push('مضعّف');
    if (/[ءأإئؤ]/.test(rootText)) tags.push('مهموز');
    if (tags.length === 1) tags.push('صحيح سالم');
    return tags;
  }
  function generateDerivatives(r) {
    if (r.length === 3) {
      const [f, a, l] = r;
      return [...new Set([`${f}ا${a}${l}`,`م${f}ا${a}${l}`,`م${f}${a}و${l}`,`م${f}${a}${l}ة`,`${f}${a}ا${l}ة`,`${f}${a}${l}`,`${f}ا${a}${l}ة`,`ت${f}${a}${l}`,`ا${f}ت${a}${l}`,`است${f}${a}${l}`,`م${f}ا${a}ي${l}`,`${f}${a}ي${l}`,`${f}${a}و${l}`,`ت${f}ا${a}${l}`])];
    }
    if (r.length === 4) {
      const [a, b, c, d] = r;
      return [...new Set([`${a}${b}${c}${d}ة`,`م${a}${b}${c}${d}`,`ت${a}${b}${c}${d}`,`${a}${b}ا${c}${d}`])];
    }
    return [r];
  }
  function weakVariants(r) {
    const v = [];
    for (let i = 0; i < r.length; i++) {
      if (r[i] === 'ء') v.push(r.slice(0, i) + 'ا' + r.slice(i + 1));
      if (r[i] === 'ا') v.push(r.slice(0, i) + 'ء' + r.slice(i + 1));
    }
    if (r.length === 3) {
      if ('اوي'.includes(r[1])) for (const c of ['و','ي','ا']) if (c !== r[1]) v.push(r[0] + c + r[2]);
      if ('اوي'.includes(r[2])) for (const c of ['و','ي','ا']) if (c !== r[2]) v.push(r[0] + r[1] + c);
    }
    return v;
  }
  function muassalKeys(r) {
    const keys = new Set([r]);
    if (r.length === 3) {
      for (const c of ['و','ي','ا']) if (c !== r[1]) keys.add(r[0] + c + r[2]);
      for (const c of ['و','ي','ا']) if (c !== r[2]) keys.add(r[0] + r[1] + c);
      for (const c of ['و','ي']) if (c !== r[0]) keys.add(c + r[1] + r[2]);
    }
    for (let i = 0; i < r.length; i++) {
      if (r[i] === 'ء') keys.add(r.slice(0, i) + 'ا' + r.slice(i + 1));
      if (r[i] === 'ا') keys.add(r.slice(0, i) + 'ء' + r.slice(i + 1));
    }
    return [...keys];
  }
  function prefixVariants(w) {
    const out = [], seen = new Set();
    const inter = [['',''],['ا','همزة الاستفهام']];
    const conj = [['',''],['و','حرف العطف (و)'],['ف','حرف العطف (ف)']];
    const fut = [['',''],['س','سين الاستقبال']];
    const prep = [['',''],['ب','حرف الجر (ب)'],['ك','حرف الجر (ك)'],['ل','حرف الجر (ل)']];
    const art = [['',''],['ال','أل التعريف']];
    for (const a of inter) for (const b of conj) for (const c of fut) for (const d of prep) for (const e of art) {
      const p = a[0] + b[0] + c[0] + d[0] + e[0];
      if (!w.startsWith(p) || w.length - p.length < 3) continue;
      const parts = [a[1],b[1],c[1],d[1],e[1]].filter(Boolean);
      const key = p + '|' + parts.join(',');
      if (!seen.has(key)) { seen.add(key); out.push({ prefix: p, desc: parts }); }
    }
    return out;
  }
  function suffixVariants(base) {
    const start = { rest: base, suffix: '', desc: [], depth: 0 };
    const out = [start], queue = [start], seen = new Set([base + '|']);
    while (queue.length) {
      const cur = queue.shift();
      if (cur.depth >= 3) continue;
      for (const [tok, desc] of SUFFIX_TOKENS) {
        if (cur.rest.length - tok.length < 3) continue;
        if (tok.length + cur.suffix.length > 6) continue;
        if (tok === 'ا' && cur.suffix) continue;
        if (!cur.rest.endsWith(tok)) continue;
        const nextRest = cur.rest.slice(0, -tok.length);
        const nextSuf = tok + cur.suffix;
        const key = nextRest + '|' + nextSuf;
        if (!seen.has(key)) {
          seen.add(key);
          const nxt = { rest: nextRest, suffix: nextSuf, desc: [desc, ...cur.desc], depth: cur.depth + 1 };
          out.push(nxt); queue.push(nxt);
        }
      }
    }
    return out;
  }

  function create(localJson, muassalJson) {
    const localMap = new Map();
    const muassalMap = new Map();
    const known = new Set();
    const proper = new Map();

    const mEntries = (muassalJson && muassalJson.entries) || {};
    for (const [k, e] of Object.entries(mEntries)) {
      const norm = normalize(k);
      const entry = { normKey: norm, rootSpaced: e.r || k, coreMeaning: e.m || '', quranicQuotes: e.q || [] };
      muassalMap.set(norm, entry);
      known.add(norm);
      const cp = entry.rootSpaced.replace(/\s+/g, '');
      if (cp && !proper.has(norm)) proper.set(norm, cp);
    }
    for (const [rawKey, e] of Object.entries(localJson || {})) {
      const p = rawKey.replace(/\s+/g, '');
      const norm = normalize(p);
      localMap.set(norm, {
        rootProper: p, verbForm: e.v || '', generalMeaning: e.g || '',
        meanings: e.m || [], derivatives: e.d || [], source: e.s || 'المعجم الوسيط / لسان العرب'
      });
      known.add(norm);
      proper.set(norm, p);
    }
    for (const g of GUARDS) {
      const ng = normalize(g);
      known.add(ng);
      if (!proper.has(ng)) proper.set(ng, g);
    }
    const sortedMuassal = [...muassalMap.values()].sort((a, b) => a.rootSpaced.localeCompare(b.rootSpaced, 'ar'));
    const findMuassal = (r) => {
      for (const k of muassalKeys(normalize(r))) if (muassalMap.has(k)) return muassalMap.get(k);
      return null;
    };

    function analyze(input) {
      const w = normalize(input);
      if (!w) return { input, normalized: '', candidates: [] };
      const cands = new Map();
      const addCand = (rn, d) => {
        if (rn.length < 3 || rn.length > 5) return;
        const ex = cands.get(rn);
        if (!ex || d.score > ex.score) cands.set(rn, d);
      };
      for (const pv of prefixVariants(w)) {
        const afterP = w.slice(pv.prefix.length);
        for (const sv of suffixVariants(afterP)) {
          const stem = sv.rest;
          if (stem.length < 3 || stem.length > 7) continue;
          for (const [tName, slots, weight] of TEMPLATES) {
            if (slots.length !== stem.length) continue;
            let rl = '', ok = true;
            for (let i = 0; i < slots.length; i++) {
              const s = slots[i], ch = stem[i];
              if (s === 'F' || s === 'A' || s === 'L' || s === 'D' || s === 'O') rl += ch;
              else if (s !== ch) { ok = false; break; }
            }
            if (!ok || rl.length < 3) continue;
            let score = weight * 10;
            const kDir = known.has(rl), lDir = localMap.has(rl), mDir = muassalMap.has(rl);
            if (kDir) score += 70; if (lDir) score += 30; if (mDir) score += 12;
            const fixed = slots.filter((s) => !'FALDO'.includes(s)).length;
            if (fixed >= 2) score += fixed * 5;
            score -= pv.prefix.length * 4 + sv.suffix.length * 4;
            if (sv.desc.length > 1) score -= (sv.desc.length - 1) * 6;
            if (pv.desc.length) score -= 1;
            if (rl.length === 4) score -= 6;
            if (rl.length === 5) score -= 14;
            if (stem === rl && rl.length === 3 && !pv.prefix && !sv.suffix) score += 8;
            addCand(rl, { rootNorm: rl, score, template: tName, stem, prefix: pv.prefix, prefixDesc: pv.desc, suffix: sv.suffix, suffixDesc: sv.desc, note: '' });
            for (const alt of weakVariants(rl)) {
              const ak = known.has(alt), al = localMap.has(alt), am = muassalMap.has(alt);
              if (ak || al || am) {
                let s2 = score - 6 - (kDir ? 70 : 0) - (lDir ? 30 : 0) - (mDir ? 12 : 0) + (ak ? 70 : 0) + (al ? 30 : 0) + (am ? 12 : 0);
                addCand(alt, { rootNorm: alt, score: s2, template: `${tName} (مع إبدال حرف علة)`, stem, prefix: pv.prefix, prefixDesc: pv.desc, suffix: sv.suffix, suffixDesc: sv.desc, note: `اِستُبدل حرف العلة في الجذر: ${spaced(rl)} ← ${spaced(alt)}` });
              }
            }
          }
          if (stem.length === 5 && stem[0] === 'ا' && stem[1] === 'ت' && stem[3] === 'ا') {
            const alt5 = 'و' + stem[2] + stem[4];
            if (known.has(alt5) || localMap.has(alt5)) {
              let s5 = 94 + (known.has(alt5) ? 70 : 0) + (localMap.has(alt5) ? 30 : 0) + (muassalMap.has(alt5) ? 12 : 0);
              addCand(alt5, { rootNorm: alt5, score: s5, template: 'اِفْتِعَال (مُدغَم الواو)', stem, prefix: pv.prefix, prefixDesc: pv.desc, suffix: sv.suffix, suffixDesc: sv.desc, note: `أصلها افتعال وقُلبت الواو تاءً: ${stem} ← ${alt5}` });
            }
          }
          if (stem.length === 4 && stem[0] === 'ا' && 'تدرزطظ'.includes(stem[1])) {
            const alt3 = 'و' + stem.slice(2);
            let s3 = 92 + (known.has(alt3) ? 70 : 0) + (localMap.has(alt3) ? 30 : 0) + (muassalMap.has(alt3) ? 12 : 0);
            addCand(alt3, { rootNorm: alt3, score: s3, template: 'اِفْتَعَلَ (مُدغَم الواو)', stem, prefix: pv.prefix, prefixDesc: pv.desc, suffix: sv.suffix, suffixDesc: sv.desc, note: `أصلها افتعل وقُلبت الواو تاءً: ${stem} ← ${alt3}` });
          }
        }
      }
      if (!cands.size) {
        const fb = w.replace(/^(وال|فال|بال|كال|لل|ال)/, '').replace(/(هما|كما|هم|هن|ها|كم|كن|نا|ني|ون|ين|وا|ات|ه|ك|ي|ت|ن)$/, '');
        if (fb.length >= 3 && fb.length <= 5) {
          addCand(fb, { rootNorm: fb, score: 40, template: 'جذر تقريبي', stem: fb, prefix: '', prefixDesc: [], suffix: '', suffixDesc: [], note: 'عرض تقريبي بعد حذف البادئات واللواحق.' });
        }
      }
      const list = [...cands.values()].sort((a, b) => b.score - a.score).slice(0, 8).map((d, idx) => {
        const k = known.has(d.rootNorm);
        const conf = k ? Math.min(98, Math.max(80, Math.floor(82 + (d.score - 80) / 12 + (idx === 0 ? 6 : 0)))) : Math.min(74, Math.max(38, Math.floor(52 + (d.score - 60) / 10)));
        const p = proper.get(d.rootNorm) || d.rootNorm;
        const local = localMap.get(d.rootNorm) || null;
        const muassal = findMuassal(p);
        const derivs = [...new Set([...(local ? local.derivatives : []), ...generateDerivatives(d.rootNorm)])];
        return { ...d, rootProper: p, spacedRoot: spaced(p), known: k, confidence: conf, tags: classify(p), localDetail: local, muassalEntry: muassal, derivatives: derivs };
      });
      return { input, normalized: w, candidates: list };
    }

    return { analyze, sortedMuassal, totalRoots: muassalMap.size + localMap.size, EXAMPLES, PATTERNS };
  }
  return { create, normalize, spaced };
})();
