(() => {
const $=id=>document.getElementById(id),token=sessionStorage.getItem("token");
if(!token||sessionStorage.getItem("usuarioPerfil")!=="admin"){location.replace("login.html");return;}
if(!["localhost","127.0.0.1"].includes(location.hostname)){$("mensagem").textContent="Disponível apenas no ambiente local DEV.";$("form").hidden=true;return;}
let requisicoes=[],devolucoes=[],produtos=[],estoques=[],ocupado=false;
async function api(path,method="GET",body){const r=await fetch(API_URL+path,{method,headers:{Authorization:"Bearer "+token,"Content-Type":"application/json"},...(body===undefined?{}:{body:JSON.stringify(body)})});if(r.status===401){sessionStorage.clear();location.replace("login.html");}if(!r.ok)throw Error("Operação não concluída (HTTP "+r.status+")");return r.json();}
const nomeProduto=id=>produtos.find(p=>p.id===id)?.nome??"Produto #"+id;
const nomeEstoque=id=>estoques.find(e=>e.id===id)?.nome??"Estoque #"+id;
const restante=i=>i.quantidade-devolucoes.filter(d=>d.requisicao_item_id===i.id).reduce((s,d)=>s+Number(d.quantidade),0);
const selecionada=()=>requisicoes.find(r=>String(r.id)===$("requisicao").value);
const item=()=>selecionada()?.itens?.find(i=>String(i.id)===$("material").value);
function atualizarLimite(){const i=item(),n=i?restante(i):0;$("disponivel").textContent="Quantidade disponível para devolução: "+n;$("quantidade").max=String(n);$("registrar").disabled=ocupado||n<=0;}
function materiais(){$("material").replaceChildren(new Option("Selecione o material",""));for(const i of selecionada()?.itens??[]){if(i.id&&restante(i)>0)$("material").add(new Option(nomeProduto(i.produtoId)+" — "+nomeEstoque(i.estoqueId),i.id));}atualizarLimite();}
$("requisicao").onchange=materiais;$("material").onchange=atualizarLimite;
async function carregar(){const [r,d,p,e]=await Promise.all([api("/movimentacoes/requisicoes"),api("/devolucoes/listar"),api("/produtos/listar"),api("/estoques/acessiveis")]);requisicoes=r.filter(x=>x.status==="FINALIZADO");devolucoes=d;produtos=p;estoques=e;$("requisicao").replaceChildren(new Option("Selecione a requisição",""));requisicoes.filter(r=>r.itens?.some(i=>i.id&&restante(i)>0)).forEach(r=>$("requisicao").add(new Option(r.codigo??"#"+r.id,r.id)));materiais();$("historico").replaceChildren();for(const d of devolucoes){const row=document.createElement("p");row.className="py-3 border-b";row.textContent="Requisição #"+d.requisicao_id+" | "+nomeProduto(d.produto_id)+" | "+nomeEstoque(d.estoque_id)+" | "+d.quantidade+" devolvidos";$("historico").append(row);}}
$("form").onsubmit=async e=>{e.preventDefault();const i=item(),quantidade=Number($("quantidade").value);if(ocupado||!i||!Number.isSafeInteger(quantidade)||quantidade<1||quantidade>restante(i)||!confirm("Confirmar retorno físico ao estoque?"))return;ocupado=true;atualizarLimite();try{await api("/devolucoes/registrar","POST",{itemId:i.id,quantidade,observacao:$("observacao").value.trim()});$("form").reset();$("mensagem").textContent="Devolução registrada.";try{await carregar();}catch(e){$("requisicao").replaceChildren();materiais();$("mensagem").textContent="Devolução registrada. Recarregue a página para atualizar os dados.";}}catch(e){$("mensagem").textContent=e.message;}finally{ocupado=false;atualizarLimite();}};
carregar().catch(e=>$("mensagem").textContent=e.message);
})();