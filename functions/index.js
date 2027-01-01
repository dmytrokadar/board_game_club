const {onDocumentCreated} = require("firebase-functions/v2/firestore");
const {onSchedule} = require("firebase-functions/v2/scheduler");
const logger = require("firebase-functions/logger");
const {initializeApp} = require("firebase-admin/app");
const {getFirestore, FieldValue, Timestamp} = require("firebase-admin/firestore");
const {getMessaging} = require("firebase-admin/messaging");

initializeApp();
const db = getFirestore();

const REGION = "europe-west3";
const TIME_ZONE = "Europe/Prague";
const DAY_MS = 24 * 60 * 60 * 1000;
const ALREADY_EXISTS = 6;
const MAX_DEVICES_PER_SEND = 500;
const DEAD_DEVICE_ERRORS = [
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token",
];

const dayFormat = new Intl.DateTimeFormat("en-CA", {timeZone: TIME_ZONE});
const startFormat = new Intl.DateTimeFormat("en-GB", {
  timeZone: TIME_ZONE, weekday: "short", day: "numeric", month: "short", hour: "2-digit", minute: "2-digit",
});

async function clubName(clubId) {
  if (!clubId) return null;
  const club = await db.doc(`clubs/${clubId}`).get();
  return club.get("name") ?? null;
}

async function saveToInbox(uid, id, notification) {
  try {
    await db.doc(`users/${uid}/notifications/${id}`).create({
      ...notification,
      read: false,
      createdAt: FieldValue.serverTimestamp(),
    });
    return true;
  } catch (error) {
    if (error.code === ALREADY_EXISTS) return false;
    throw error;
  }
}

async function sendPush(uids, notification) {
  const snapshots = await Promise.all(uids.map((uid) => db.collection(`users/${uid}/devices`).get()));
  const devices = snapshots.flatMap((snapshot) => snapshot.docs);
  let sent = 0;
  for (let i = 0; i < devices.length; i += MAX_DEVICES_PER_SEND) {
    const part = devices.slice(i, i + MAX_DEVICES_PER_SEND);
    const response = await getMessaging().sendEachForMulticast({
      tokens: part.map((device) => device.id),
      data: notification,
      android: {priority: "high"},
    });
    sent += response.successCount;
    const dead = part.filter((_, j) => DEAD_DEVICE_ERRORS.includes(response.responses[j].error?.code));
    await Promise.all(dead.map((device) => device.ref.delete()));
  }
  logger.info("Push sent", {type: notification.type, users: uids.length, devices: devices.length, sent});
}

async function notify(uids, id, notification) {
  const saved = await Promise.all(uids.map((uid) => saveToInbox(uid, id, notification)));
  const newlyNotified = uids.filter((_, i) => saved[i]);
  if (newlyNotified.length > 0) await sendPush(newlyNotified, notification);
}

exports.onEventCreated = onDocumentCreated({document: "events/{eventId}", region: REGION}, async (event) => {
  const clubEvent = event.data?.data();
  if (!clubEvent?.startAt || clubEvent.startAt.toMillis() < Date.now()) return;

  const [users, club] = await Promise.all([db.collection("users").select().get(), clubName(clubEvent.clubId)]);
  const start = startFormat.format(clubEvent.startAt.toDate());
  await notify(users.docs.map((user) => user.id), `event-${event.params.eventId}`, {
    type: "event",
    title: `New event: ${clubEvent.title}`,
    body: club ? `${start}, ${club}` : start,
    targetRoute: "event",
    targetId: event.params.eventId,
  });
});

exports.onPurchaseRequested = onDocumentCreated(
    {document: "purchaseRequests/{requestId}", region: REGION},
    async (event) => {
      const request = event.data?.data();
      if (!request?.sellerId || request.sellerId === request.buyerId) return;

      const [listing, buyer] = await Promise.all([
        db.doc(`listings/${request.listingId}`).get(),
        db.doc(`users/${request.buyerId}`).get(),
      ]);
      await notify([request.sellerId], `purchase-${event.id}`, {
        type: "purchase",
        title: "New purchase request",
        body: `@${buyer.get("username") ?? "somebody"} wants to buy ${listing.get("title") ?? "your game"}`,
        targetRoute: "sales",
        targetId: request.listingId,
      });
    },
);

exports.remindDueLoans = onSchedule({schedule: "0 9 * * *", timeZone: TIME_ZONE, region: REGION}, async () => {
  const now = Date.now();
  const tomorrow = dayFormat.format(new Date(now + DAY_MS));
  const loans = await db.collection("loans")
      .where("dueAt", ">=", Timestamp.fromMillis(now))
      .where("dueAt", "<", Timestamp.fromMillis(now + 2 * DAY_MS))
      .get();
  const due = loans.docs.filter((loan) =>
    loan.get("status") !== "returned" && dayFormat.format(loan.get("dueAt").toDate()) === tomorrow);

  await Promise.all(due.map(async (loan) => {
    const game = await db.doc(`games/${loan.get("gameId")}`).get();
    if (game.get("available") !== false) return;
    const club = await clubName(loan.get("clubId"));
    await notify([loan.get("userId")], `loan-${loan.id}`, {
      type: "loan",
      title: `Return ${loan.get("gameName")} tomorrow`,
      body: club ? `Bring it back to ${club}.` : "Bring it back to the club.",
      targetRoute: "game",
      targetId: loan.get("gameId"),
    });
  }));
});
