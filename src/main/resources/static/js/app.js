document.addEventListener("DOMContentLoaded", () => {

    if (window.lucide) {
        lucide.createIcons();
    }

    const dateElement = document.getElementById("currentDate");

    if (dateElement) {
        dateElement.textContent = new Intl.DateTimeFormat("en-IN", {
            day: "numeric",
            month: "short",
            year: "numeric"
        }).format(new Date());
    }

}); function togglePassword(button) {
    const input = button.parentElement.querySelector("input");
    const visible = input.type === "password";

    input.type = visible ? "text" : "password";

    button.setAttribute(
        "aria-label",
        visible ? "Hide password" : "Show password"
    );

    button.innerHTML = visible
        ? '<i data-lucide="eye-off"></i>'
        : '<i data-lucide="eye"></i>';

    if (window.lucide) {
        lucide.createIcons();
    }
}

document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll('.search-form input[type="search"]')
        .forEach(input => {
            const originalValue = input.value;

            input.addEventListener("input", () => {
                if (originalValue && !input.value.trim()) {
                    input.value = "";
                    input.form.requestSubmit();
                }
            });
        });
}); document.addEventListener("DOMContentLoaded", () => {
    document.querySelectorAll(".notice:not(.error-notice)")
        .forEach(notice => {
            setTimeout(() => {
                notice.classList.add("notice-dismiss");
                setTimeout(() => notice.remove(), 300);
            }, 3000);
        });
}); document.addEventListener("wheel", event => {
    const field = document.activeElement;

    if (field instanceof HTMLInputElement &&
        field.type === "number") {
        field.blur();
    }
}, { capture: true, passive: true });
document.addEventListener('DOMContentLoaded',()=>{const input=document.getElementById('conversionSearch');if(input)input.addEventListener('input',()=>{document.querySelectorAll('.conversion-row').forEach(row=>row.hidden=!row.textContent.toLowerCase().includes(input.value.trim().toLowerCase()));});});

/* Phase 15.2: progressive visual analytics; source tables remain accessible. */
document.addEventListener('DOMContentLoaded', () => {
  const el=(tag,cls,text)=>{const n=document.createElement(tag);if(cls)n.className=cls;if(text!==undefined)n.textContent=text;return n;};
  const palette={PAID:'#719b68',PARTIAL:'#d8ac60',OVERDUE:'#ce8179',UNPAID:'#8ca9ce',ISSUED:'#8ca9ce',ACCEPTED:'#719b68',CONVERTED:'#9b83c6',DECLINED:'#ce8179',EXPIRED:'#d8ac60',DRAFT:'#a7afa7',CANCELLED:'#a7afa7'};
  document.querySelectorAll('form[method="get"]').forEach(f=>{
    if(!f.matches('.search-form,.finance-filters')&&!f.querySelector('.finance-filters'))return;
    f.classList.add('unified-filter');
    f.querySelectorAll('button').forEach(b=>{if(b.textContent.trim()==='Export CSV')b.classList.add('filter-export');else if(/^(Search|Apply filters)$/i.test(b.textContent.trim())){b.classList.remove('btn-secondary');b.classList.add('btn-primary');}});
    f.querySelectorAll('a').forEach(a=>{if(a.textContent.trim()==='Clear')a.classList.add('filter-clear');});
  });
  function donut(panel,entries){
    const total=entries.reduce((s,x)=>s+x[1],0);if(!total){panel.append(el('p','chart-empty','No records to chart yet.'));return;}
    const wrap=el('div','visual-donut-wrap'),ring=el('div','visual-donut'),center=el('div','visual-donut-center'),legend=el('div','visual-legend');let pos=0;
    ring.style.background='conic-gradient('+entries.map(([k,v])=>{const start=pos;pos+=v/total*100;return `${palette[k]||'#9ba79b'} ${start}% ${pos}%`;}).join(',')+')';
    center.append(el('strong','',String(total)),el('small','','Documents'));ring.append(center);ring.setAttribute('aria-hidden','true');
    entries.forEach(([k,v])=>{const r=el('div','visual-legend-row'),dot=el('i','visual-dot');dot.style.background=palette[k]||'#9ba79b';r.append(dot,el('span','',k.replaceAll('_',' ')),el('strong','',`${v} (${Math.round(v/total*100)}%)`));legend.append(r);});wrap.append(ring,legend);panel.append(wrap);
  }
  const panels=[...document.querySelectorAll('.page-content .panel')];
  const status=panels.find(p=>p.querySelector('h2')?.textContent.trim()==='Invoice status distribution');
  if(status){const rows=[...status.querySelectorAll('.finance-status')];donut(status,rows.map(r=>[r.querySelector('.billing-status').textContent.trim(),Number(r.querySelector('strong').textContent)]).filter(x=>x[1]>0));rows.forEach(r=>r.hidden=true);}
  const trend=panels.find(p=>p.querySelector('h2')?.textContent.trim()==='Monthly billing and receipts');
  if(trend){const groups=new Map();trend.querySelectorAll('tbody tr').forEach(r=>{const c=[...r.cells].map(x=>x.textContent.trim());const [currency,month]=c[0].split(' / ');if(!month)return;const vals=c.slice(1).map(Number);if(vals.every(Number.isFinite)){if(!groups.has(currency))groups.set(currency,[]);groups.get(currency).push([month,...vals]);}});
    const chart=el('div','visual-trends');for(const [currency,rows] of groups){rows.sort((a,b)=>a[0].localeCompare(b[0]));const section=el('div','visual-trend');section.append(el('h3','',currency+' · Monthly activity'));const legend=el('p','chart-key','■ Billed   /   ▧ Received');section.append(legend);const scroll=el('div','chart-scroll'),plot=el('div','chart-plot');const max=Math.max(1,...rows.flatMap(r=>r.slice(1)));rows.forEach(([month,billed,received])=>{const col=el('div','chart-column'),bars=el('div','chart-bars');[billed,received].forEach((v,i)=>{const bar=el('div',i?'chart-bar received':'chart-bar billed');bar.style.height=`${Math.max(0,v/max*100)}%`;bar.title=`${month} · ${i?'Received':'Billed'}: ${currency} ${v.toLocaleString()}`;bar.tabIndex=0;bar.setAttribute('aria-label',bar.title);bars.append(bar);});col.append(bars,el('small','',month));plot.append(col);});scroll.append(plot);section.append(el('p','chart-scale',`Scale: 0 to ${currency} ${max.toLocaleString()}`),scroll);chart.append(section);}if(!groups.size)chart.append(el('p','chart-empty','No monthly activity for these filters.'));trend.insertBefore(chart,trend.querySelector('.table-wrapper'));const table=trend.querySelector('.table-wrapper');const details=el('details','chart-data');details.append(el('summary','','View exact monthly values'));table.before(details);details.append(table);}
  const heading=document.querySelector('.page-heading h1');if(heading?.textContent.startsWith('Welcome,')){for(const title of ['Invoices','Quotations']){const p=panels.find(x=>x.querySelector('h3')?.textContent.trim()===title);if(!p)continue;const counts={};p.querySelectorAll('tbody .billing-status').forEach(b=>{const k=b.dataset.status||b.textContent.trim();counts[k]=(counts[k]||0)+1;});const chart=el('section','panel visual-portal-chart');chart.append(el('h3','',title+' by status'));donut(chart,Object.entries(counts));p.before(chart);}}
  document.querySelectorAll('.metrics-grid').forEach(g=>{g.classList.add('visual-metrics');});
});
