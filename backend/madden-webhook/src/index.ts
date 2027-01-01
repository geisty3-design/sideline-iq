/**
 * Firebase Cloud Function (2nd Gen) Webhook Receiver for Madden NFL 27 Companion App Franchise Data Exports.
 *
 * Usage in Madden NFL 27 Companion App:
 *   Export URL: https://<region>-<project-id>.cloudfunctions.net/madden27ExportWebhook?leagueId=MY_LEAGUE
 *   The Companion App POSTs `/<platform>/<leagueId>/team/<teamId>/roster` (and `/leagueteams`, `/standings`).
 *   Sideline IQ on Pixel 10 Pro XL pulls GET `?leagueId=MY_LEAGUE` and runs an idempotent Room `@Transaction` upsert.
 */
import { onRequest } from "firebase-functions/v2/https";
import * as admin from "firebase-admin";

if (!admin.apps.length) {
  admin.initializeApp();
}

const db = admin.firestore();

export const madden27ExportWebhook = onRequest(
  { region: "us-east1", cors: true, maxInstances: 5 },
  async (req, res) => {
    const leagueId = String(req.query.leagueId || "DEFAULT_LEAGUE").trim();
    const docRef = db.collection("madden27_exports").doc(leagueId);

    if (req.method === "POST") {
      const body = req.body ?? {};
      const rosterInfoList = Array.isArray(body.rosterInfoList) ? body.rosterInfoList : [];
      await docRef.set(
        {
          leagueId,
          exportedAtEpochMs: Date.now(),
          rosterCount: rosterInfoList.length,
          rosterInfoList,
        },
        { merge: true }
      );
      res.status(200).json({ ok: true, leagueId, upserted: rosterInfoList.length });
      return;
    }

    if (req.method === "GET") {
      const snap = await docRef.get();
      if (!snap.exists) {
        res.status(404).json({ error: "No export staged yet for leagueId", leagueId });
        return;
      }
      res.status(200).json(snap.data());
      return;
    }

    res.status(405).json({ error: "Method not allowed" });
  }
);
