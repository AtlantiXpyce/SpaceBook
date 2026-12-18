• A booking occupies the half-open interval [start_at, end_at): a 10:00–11:00 booking and an 11:00–12:00 booking do not overlap.
• Minimum duration is 30 min and maximum is 8 h; start and end times must fall on 30-minute boundaries.
• Bookings cannot be made in the past or more than 60 days in advance.
• Only PENDING and CONFIRMED bookings occupy a slot.
• A PENDING booking expires after 15 min (expires_at).
• The user can cancel a CONFIRMED booking up to 2 h before it starts; an admin can cancel at any time but must give a reason.