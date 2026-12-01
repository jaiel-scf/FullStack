(() => {
const $ = id => document.getElementById(id);
const token = sessionStorage.getItem("token");
if (!token || sessionStorage.getItem("usuarioPerfil") !== "admin") { location.replace("login.html"); return; }
if (!["localhost","127.0.0.1"].includes(location.hostname)) { $("mensagem").textContent="Ambiente institucional disponível apenas localmente até a implantação DEV."; document.querySelectorAll("form,select").forEach(e=>e.hidden=true); return; }
$("botaoSair").addEventListener("click",()=>sessionStorage.clear());
const secao = new URLSearchParams(location.search).get("secao") || "estoques";
const atual = ["estoques","departamentos","grupos","permissoes"].includes(secao)?secao:"estoques";
const titulos = {estoques:["Estoques","Gerencie os locais de controle de materiais."],departamentos:["Departamentos","Cadastre os setores que solicitam materiais."],grupos:["Grupos de produtos","Classifique os materiais de cada estoque."],permissoes:["Permissões de usuários","Defina os acessos dos colaboradores."]};
$("tituloAdmin").textContent=titulos[atual][0];$("descricaoAdmin").textContent=titulos[atual][1];$("tituloCadastro").textContent="Cadastrar e editar "+titulos[atual][0].toLowerCase();
$("painelCadastro").hidden=!["estoques","departamentos"].includes(atual);$("painelGrupos").hidden=atual!=="grupos";$("painelPermissoes").hidden=atual!=="permissoes";$("tipo").value=atual==="departamentos"?"departamentos":"estoques";
let estoques=[], departamentos=[], editId=null, grupoId=null, revisao=0;
async function api(path, method="GET", body) {
 const response=await fetch(API_URL+path,{method,headers:{Authorization:"Bearer "+token,"Content-Type":"application/json"},...(body===undefined?{}:{body:JSON.stringify(body)})});
 if(response.status===401){sessionStorage.clear();location.replace("login.html");throw Error("Sessão expirada");}
 if(!response.ok) throw Error("Não foi possível concluir a operação (HTTP "+response.status+").");
 return response.status===204?null:response.json();
}
function executar(fn){return async e=>{e?.preventDefault();try{await fn();$("mensagem").textContent="";}catch(err){$("mensagem").textContent=err.message;}}}
function opcoes(el,items,label){const anterior=el.value;el.replaceChildren(new Option(label,""));items.forEach(i=>el.add(new Option(i.nome,i.id)));if(items.some(i=>String(i.id)===anterior))el.value=anterior;}
function linhas(el,items,editar){el.replaceChildren();if(!items.length){el.textContent="Nenhum registro cadastrado.";return;}for(const item of items){const row=document.createElement("div");row.className="flex justify-between items-center border-b border-slate-200 py-3";const nome=document.createElement("span");nome.textContent=item.nome+(item.ativo===false?" (inativo)":"");const btn=document.createElement("button");btn.type="button";btn.className="text-blue-600 font-semibold";btn.textContent="Editar";btn.onclick=()=>editar(item);row.append(nome,btn);el.append(row);}}
function renderCadastros(){linhas($("registros"),$("tipo").value==="estoques"?estoques:departamentos,i=>{editId=i.id;$("nome").value=i.nome;$("cancelar").hidden=false;$("nome").focus();});}
async function carregar(){[estoques,departamentos]=await Promise.all([api("/estoques/listar"),api("/departamentos/listar")]);renderCadastros();opcoes($("estoqueGrupo"),estoques.filter(i=>i.ativo),"Selecione o estoque");if(atual==="grupos")await carregarGrupos();if(atual==="permissoes")await carregarPermissoes();}
async function carregarGrupos(){grupoId=null;$("nomeGrupo").value="";$("cancelarGrupo").hidden=true;const id=$("estoqueGrupo").value;const grupos=id?await api("/estoques/"+id+"/grupos"):[];linhas($("grupos"),grupos,i=>{grupoId=i.id;$("nomeGrupo").value=i.nome;$("cancelarGrupo").hidden=false;$("nomeGrupo").focus();});}
function caixas(el,items,ids){el.replaceChildren();items.filter(i=>i.ativo).forEach(i=>{const label=document.createElement("label");label.className="flex items-center gap-2 py-2";const input=document.createElement("input");input.type="checkbox";input.value=i.id;input.checked=ids.includes(i.id);label.append(input,document.createTextNode(i.nome));el.append(label);});}
async function carregarPermissoes(){const n=++revisao,id=$("usuario").value;$("salvarPermissoes").disabled=true;$("vinculosEstoques").replaceChildren();$("vinculosDepartamentos").replaceChildren();if(!id)return;const dados=await api("/usuarios/"+id+"/permissoes");if(n!==revisao)return;caixas($("vinculosEstoques"),estoques,dados.estoques);caixas($("vinculosDepartamentos"),departamentos,dados.departamentos);$("salvarPermissoes").disabled=false;}
$("tipo").onchange=()=>{editId=null;$("nome").value="";$("cancelar").hidden=true;renderCadastros();};
$("cancelar").onclick=()=>{editId=null;$("nome").value="";$("cancelar").hidden=true;};
$("cadastro").onsubmit=executar(async()=>{const base="/"+$("tipo").value;await api(base+(editId?"/"+editId:"/registrar"),editId?"PUT":"POST",{nome:$("nome").value.trim()});editId=null;$("nome").value="";$("cancelar").hidden=true;await carregar();});
$("estoqueGrupo").onchange=executar(carregarGrupos);
$("cancelarGrupo").onclick=()=>{grupoId=null;$("nomeGrupo").value="";$("cancelarGrupo").hidden=true;};
$("grupoForm").onsubmit=executar(async()=>{const base="/estoques/"+$("estoqueGrupo").value+"/grupos";await api(base+(grupoId?"/"+grupoId:""),grupoId?"PUT":"POST",{nome:$("nomeGrupo").value.trim()});await carregarGrupos();});
$("usuario").onchange=executar(carregarPermissoes);
$("permissoes").onsubmit=executar(async()=>{const ids=id=>Array.from($(id).querySelectorAll("input:checked"),e=>Number(e.value));const usuario=$("usuario").value;if(!usuario)return;await api("/usuarios/"+usuario+"/permissoes","PUT",{estoques:ids("vinculosEstoques"),departamentos:ids("vinculosDepartamentos")});await carregarPermissoes();});
executar(async()=>{if(atual==="permissoes")opcoes($("usuario"),await api("/usuarios/listar"),"Selecione o usuário");await carregar();})();
})();
