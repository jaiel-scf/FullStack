document.addEventListener("DOMContentLoaded", async () => {
 const nav=document.querySelector(".sidebar nav");
 const token=sessionStorage.getItem("token");
 if(!nav || !token || !["localhost","127.0.0.1"].includes(location.hostname)) return;
 const admin=sessionStorage.getItem("usuarioPerfil")==="admin";
 function link(label,href){const a=document.createElement("a");a.href=href;a.className="sidebar-link block rounded-xl px-3 py-2 text-slate-300";a.textContent=label;return a;}
 if(admin)nav.append(link("Administração","administracao.html"));
 try {
 const r=await fetch(API_URL+"/estoques/acessiveis",{headers:{Authorization:"Bearer "+token}});
 if(r.status===401){sessionStorage.clear();location.replace("login.html");return;}
 if(!r.ok)throw Error("Não foi possível carregar estoques");
 const estoques=await r.json();
 for(const estoque of estoques){
 const d=document.createElement("details");d.className="text-slate-300 rounded-xl";
 const s=document.createElement("summary");s.className="cursor-pointer px-3 py-3 font-semibold";s.textContent=estoque.nome;d.append(s);
 const id=encodeURIComponent(estoque.id);
 d.append(link("Estoque","estoque-institucional.html?estoque="+id),link("Produtos","estoque-institucional.html?estoque="+id+"&modo=produtos"));
 nav.append(d);
 }
 }catch(e){const p=document.createElement("p");p.className="text-sm text-slate-400 px-3";p.textContent=e.message;nav.append(p);}
});