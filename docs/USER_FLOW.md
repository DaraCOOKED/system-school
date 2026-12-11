# User flow

## Requester

1. Open Request Services. Select Material Request. The remaining three service cards show Coming Soon.
2. Sign in with an authorized account when prompted and return to the form.
3. Confirm the read-only requester details, answer the approved original questions and add up to 20 materials with separate quantities. The picker shows material names and units without inventory quantities.
4. Submit. The backend validates positive whole quantities and saves a Pending request even when stock is insufficient. The confirmation shows the reference and explains when the confirmation email will arrive.
5. Receive a decision notification. An approval includes the scheduled pickup date and time in Asia/Phnom Penh. A delay includes its reason and optional expected availability date. A rejection includes its reason.

## Administrator

1. Open the Admin icon and sign in through the dedicated page.
2. View the dashboard or open a request. Check its requested quantities, current stock and decision history.
3. Approve when all items can be fulfilled, delay a pending request with a reason, or reject with a reason. A delayed request remains active for manual approval or rejection later. Approval deducts stock and records movements.
4. Set a future pickup date and time when approving. Check notification status and resend a failed or stale pending notification where allowed.
5. Restock, adjust, or deactivate inventory, view movement history, and manage authorized teacher accounts.

The current public route displays the four services. The Material Request route displays the requester and materials sections with a visible missing-questions notice. The sign-in pages are interface shells while backend authentication is pending.
