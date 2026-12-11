# Payment provider selection gate

A payment processor must not be selected from a guessed location or a pricing preference.

Before implementation, verify all of the following for the seller's actual registered country:

- The provider onboards individuals or businesses in that country.
- Payouts can be received into the seller's supported bank account.
- Digital software subscriptions and one-time lifetime purchases are allowed.
- Recurring billing, cancellation, refunds, disputes, and customer receipts are supported.
- Signed webhooks and sandbox/test mode are available.
- The provider's merchant-of-record or tax responsibilities are clear.
- The provider permits the planned direct website distribution model.

Do not collect card numbers on Noor Al-Abad servers. Use provider-hosted checkout or provider-controlled payment components.

No live payment key should be requested or added until the provider and seller-country eligibility are confirmed.
