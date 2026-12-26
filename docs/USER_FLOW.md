# User flow

## Requester

1. Open Request Services. Select Material Request. The remaining three service cards show Coming Soon.
2. Sign in with an authorized account when prompted and return to the form.
3. Confirm the read-only requester details, answer the approved original questions and add up to 20 materials with separate quantities. The picker shows material names and units without inventory quantities.
4. Submit. The backend validates positive whole quantities and saves a Pending request even when stock is insufficient. The confirmation shows the reference and explains when the confirmation email will arrive.
5. Receive a decision notification. An approval includes the scheduled pickup date and time in Asia/Phnom Penh. A delay includes its reason and required estimated availability date. A rejection includes its reason.

## Administrator

1. Open the Admin icon and sign in through the dedicated page.
2. View the dashboard or open a request. Check its requested quantities, current stock and decision history.
   On the Material Requests list, hover over a row or focus its Preview button to inspect current stock and status. The preview offers Approve, Delay and Reject for Pending requests; Approve and Reject for Delayed requests; and a read-only decision summary for final requests. Selecting an action opens a confirmation dialog without leaving the list.
3. Approve when all items can be fulfilled, delay a pending request with a reason, or reject with a reason. A delayed request remains active for manual approval or rejection later. Approval deducts stock and records movements.
4. Set a future Phnom Penh pickup date and time and optional instructions when approving. Check the test-recipient banner and notification history. Retry a failed or interrupted notification independently of the decision where allowed.
5. Restock, adjust, or deactivate inventory, view movement history, and manage authorized teacher accounts.

The sign-in and request pages use server authentication. Each decision modal shows the request summary and automatic email notice. Approval, delay and rejection have separate required inputs; stock shortages are visible only to admins. Saved decisions and provider acceptance are reported separately. See [Resend setup](EMAIL_SETUP.md) for demonstration and production instructions.
