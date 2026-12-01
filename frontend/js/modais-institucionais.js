(() => {
 function preparar(){
  for(const dialog of document.querySelectorAll("dialog")){
   if(dialog.dataset.siaModal)return;
   dialog.dataset.siaModal="true";
   const fechar=()=>{if(dialog.querySelector('button[type="submit"]:disabled, button:not([type]):disabled'))return;dialog.requestClose?dialog.requestClose():dialog.close();};
   const x=document.createElement("button");x.type="button";x.className="sia-modal-fechar";x.setAttribute("aria-label","Fechar janela");x.title="Fechar";x.textContent="×";x.addEventListener("click",fechar);dialog.prepend(x);
   let fora=false;
   const externo=e=>{const r=dialog.getBoundingClientRect();return e.target===dialog&&(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom);};
   dialog.addEventListener("pointerdown",e=>{fora=externo(e);});
   dialog.addEventListener("click",e=>{if(fora&&externo(e))fechar();fora=false;});
   dialog.addEventListener("cancel",e=>{if(dialog.querySelector('button[type="submit"]:disabled, button:not([type]):disabled'))e.preventDefault();});
  }
 }
 if(document.readyState==="loading")document.addEventListener("DOMContentLoaded",preparar);else preparar();
})();
