let token = sessionStorage.getItem('token');
let claimId = null;
let activePolicyId = Number(sessionStorage.getItem('policyId')) || 1001;
let claimCount = 0;
let approvedCount = 0;
let payoutTotal = 0;
const $ = id => document.getElementById(id);
function returnToLogin(message){ token=null; sessionStorage.removeItem('token'); sessionStorage.removeItem('policyId'); claimId=null; activePolicyId=1001; claimCount=0; approvedCount=0; payoutTotal=0; $('loginPanel').classList.remove('hidden'); $('dashboard').classList.add('hidden'); setPolicyId(activePolicyId); updateSummary(); setMessage('loginMessage',message,true); }
const api = async (path, options = {}) => {
  const headers = {'Content-Type': 'application/json', ...(options.headers || {})};
  if (token) headers.Authorization = `Bearer ${token}`;
  const response = await fetch(path, {...options, headers});
  const body = await response.json().catch(() => ({}));
  if (response.status === 401 && path !== '/auth/login') returnToLogin('Your session has expired. Please log in again.');
  if (!response.ok) throw Object.assign(new Error(body.reason || body.error || `Request failed (${response.status})`), {body});
  return body;
};
function showDashboard(){ $('loginPanel').classList.add('hidden'); $('dashboard').classList.remove('hidden'); }
function setPolicyId(id){ activePolicyId=Number(id); sessionStorage.setItem('policyId', activePolicyId); $('policyId').value=activePolicyId; $('claimPolicyId').value=activePolicyId; }
function setMessage(id, text, error = false){ const node=$(id); node.textContent=text; node.className=`message${error ? ' error' : ''}`; }
function updateSummary(){ $('summaryPolicies').textContent=activePolicyId ? '1' : '0'; $('summaryClaims').textContent=String(claimCount); $('summaryApproved').textContent=String(approvedCount); $('summaryPayouts').textContent=`$${payoutTotal.toFixed(2)}`; }
function setResultState(status){ const badge=$('statusBadge'); badge.textContent=status || 'WAITING'; badge.className=`badge ${(status || 'pending').toLowerCase()}`; }
function render(result){ $('resultClaim').textContent=result.id ?? claimId ?? '-'; $('resultStatus').textContent=result.status ?? 'Pending'; $('resultSettlement').textContent=result.settlementId ?? '-'; $('resultPayout').textContent=result.payoutAmount == null ? '$0.00' : `$${Number(result.payoutAmount).toFixed(2)}`; $('resultReason').textContent=result.reason ?? 'Submit a claim to begin verification.'; $('resultReasonDetail').textContent=result.reason ?? '-'; setResultState(result.status || 'PENDING'); }
async function refreshClaimHistory(){
  try {
    const history=await api('/claims');
    $('historyTotal').textContent=history.totalClaims;
    $('historyApproved').textContent=history.approved;
    $('historyRejected').textContent=history.rejected;
    $('historyPending').textContent=history.pending;
    const rows=$('claimHistoryRows');
    rows.replaceChildren();
    if(!history.claims.length){ const row=document.createElement('tr'); const cell=document.createElement('td'); cell.colSpan=6; cell.textContent='No claims found for this account.'; row.append(cell); rows.append(row); }
    for(const claim of history.claims){
      const row=document.createElement('tr');
      for(const value of [claim.claimId,claim.policyId,claim.claimType,`$${Number(claim.claimAmount).toFixed(2)}`,claim.status,`$${Number(claim.payoutAmount).toFixed(2)}`]){ const cell=document.createElement('td'); cell.textContent=value ?? '-'; row.append(cell); }
      rows.append(row);
    }
    setMessage('historyMessage','Claim history updated');
  } catch(error){ setMessage('historyMessage',error.message,true); }
}
setPolicyId(activePolicyId); updateSummary();
if(token){ showDashboard(); refreshClaimHistory(); }
$('loginForm').addEventListener('submit', async event => { event.preventDefault(); try { const result=await api('/auth/login',{method:'POST',body:JSON.stringify({username:$('username').value,password:$('password').value})}); token=result.token; sessionStorage.setItem('token',token); setMessage('loginMessage','Authenticated'); showDashboard(); refreshClaimHistory(); } catch(error){ setMessage('loginMessage',error.message,true); }});
$('refreshClaimHistory').addEventListener('click', refreshClaimHistory);
$('logout').addEventListener('click', () => { token=null; sessionStorage.removeItem('token'); location.reload(); });
$('policyForm').addEventListener('submit', async event => { event.preventDefault(); try { const body={id:Number($('policyId').value),policyNumber:$('policyNumber').value,customerName:$('customerName').value,insuranceType:$('insuranceType').value,premium:Number($('premium').value),status:$('status').value,coverageLimit:Number($('coverageLimit').value),deductible:Number($('deductible').value)}; const result=await api('/insurance',{method:'POST',body:JSON.stringify(body)}); setPolicyId(result.id); $('policyState').textContent='Saved and linked to claims'; setMessage('policyMessage',`Policy ${result.id} saved`); updateSummary(); } catch(error){ setMessage('policyMessage',error.message,true); }});
$('loadPolicy').addEventListener('click', async () => { const id=$('policyId').value || activePolicyId; try { const result=await api(`/insurance/${id}`); setPolicyId(result.id); for(const [field,value] of Object.entries({policyNumber:result.policyNumber,customerName:result.customerName,insuranceType:result.insuranceType,premium:result.premium,status:result.status,coverageLimit:result.coverageLimit,deductible:result.deductible})) if($(field)) $(field).value=value; $('policyState').textContent='Loaded from policy registry'; setMessage('policyMessage',`Policy ${result.id} loaded`); updateSummary(); } catch(error){ setMessage('policyMessage',error.message,true); }});
$('claimForm').addEventListener('submit', async event => { event.preventDefault(); try { const result=await api('/claims',{method:'POST',body:JSON.stringify({policyId:Number($('claimPolicyId').value || activePolicyId),claimType:$('claimType').value,claimAmount:Number($('claimAmount').value)})}); claimId=result.id; claimCount+=1; render(result); setMessage('claimMessage',`Claim ${claimId} submitted`); updateSummary(); refreshClaimHistory(); } catch(error){ setMessage('claimMessage',error.message,true); }});
$('processClaim').addEventListener('click', async () => { if(!claimId){ setMessage('claimMessage','Submit a claim first',true); return; } try { const result=await api(`/claims/${claimId}/process`,{method:'POST'}); render(result); if(result.status==='APPROVED'){ approvedCount+=1; payoutTotal+=Number(result.payoutAmount || 0); } setMessage('claimMessage','Claim processed'); updateSummary(); refreshClaimHistory(); } catch(error){ render(error.body || {}); setMessage('claimMessage',error.message,true); }});
