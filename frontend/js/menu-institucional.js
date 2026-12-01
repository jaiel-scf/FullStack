document.addEventListener("DOMContentLoaded",async()=>{
 const nav=document.querySelector(".sidebar nav"),token=sessionStorage.getItem("token");
 if(!nav||!token||!["localhost","127.0.0.1"].includes(location.hostname))return;
 const admin=sessionStorage.getItem("usuarioPerfil")==="admin";
 const pagina=location.pathname.split("/").pop(),params=new URLSearchParams(location.search);
 const sidebar=nav.closest(".sidebar");
 sidebar.style.width="min(18rem, 100%)";
 const layout=sidebar.parentElement;
 const media=matchMedia("(max-width:767px)");
 function responsivo(){layout.style.flexDirection=media.matches?"column":"";sidebar.style.minHeight=media.matches?"auto":"";}
 media.addEventListener("change",responsivo);responsivo();
 function link(label,href,icon){const a=document.createElement("a");a.href=href;a.className="sidebar-link flex items-center gap-3 rounded-xl px-3 py-3 font-semibold text-slate-300";if(icon){const img=document.createElement("img");img.src="assets/icons/"+icon;img.alt="";img.className="w-5 h-5 brightness-0 invert";a.append(img);}const span=document.createElement("span");span.textContent=label;a.append(span);const u=new URL(href,location.href);if(u.pathname.split("/").pop()===pagina&&(!u.search||u.searchParams.get("estoque")===params.get("estoque")&&(u.searchParams.get("modo")??"saldo")===(params.get("modo")??"saldo"))){a.classList.add("active");a.setAttribute("aria-current","page");}return a;}
 nav.replaceChildren(link("Requisições","requisicoes-institucional.html","clipboard-list.svg"));
 const area=document.createElement("div");nav.append(area);
 if(admin){nav.append(link("Administração","administracao.html","user-plus.svg"),link("Usuários","usuarios.html","user-round.svg"));}
 const sair=document.getElementById("botaoSair");if(sair)sair.addEventListener("click",e=>{e.preventDefault();sessionStorage.clear();location.replace("login.html?logout=1");});
 try{const r=await fetch(API_URL+"/estoques/acessiveis",{headers:{Authorization:"Bearer "+token}});if(r.status===401){sessionStorage.clear();location.replace("login.html");return;}if(!r.ok)throw Error("Não foi possível carregar estoques");for(const estoque of await r.json()){const d=document.createElement("details");d.className="text-slate-300 rounded-xl";const s=document.createElement("summary");s.className="cursor-pointer px-3 py-3 font-semibold";s.textContent=estoque.nome;d.append(s);const id=encodeURIComponent(estoque.id);d.open=params.get("estoque")===String(estoque.id);d.append(link("Estoque","estoque-institucional.html?estoque="+id,"package (1).svg"),link("Produtos","estoque-institucional.html?estoque="+id+"&modo=produtos","package (1).svg"));if(admin)d.append(link("Entradas","entrada-institucional.html?estoque="+id,"package-plus.svg"),link("Devoluções","devolucoes-institucional.html?estoque="+id,"clipboard-list.svg"));area.append(d);}}catch(e){area.textContent=e.message;area.className="text-slate-400 text-sm";}
});