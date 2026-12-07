import {
  collection,
  doc,
  onSnapshot,
  orderBy,
  query,
  setDoc,
  updateDoc,
  where,
} from "firebase/firestore";
import { getFirebaseDb } from "@/config/firebase";
import type {
  Feedback,
  SupportTicket,
  TicketResponse,
  TicketStatus,
} from "@/types/admin";

export function observeAllTickets(
  onData: (tickets: SupportTicket[]) => void,
  onError: (msg: string) => void
): () => void {
  const db = getFirebaseDb();
  const q = query(
    collection(db, "support_tickets"),
    orderBy("createdAt", "desc")
  );
  return onSnapshot(
    q,
    (snap) => {
      onData(
        snap.docs.map((d) => ({
          ...(d.data() as SupportTicket),
          ticketId: (d.data() as SupportTicket).ticketId || d.id,
        }))
      );
    },
    (err) => onError(err.message)
  );
}

export async function updateTicketStatus(
  ticketId: string,
  status: TicketStatus
): Promise<void> {
  const db = getFirebaseDb();
  await updateDoc(doc(db, "support_tickets", ticketId), {
    status,
    updatedAt: Date.now(),
  });
}

export function observeTicketResponses(
  ticketId: string,
  onData: (responses: TicketResponse[]) => void
): () => void {
  const db = getFirebaseDb();
  const q = query(
    collection(db, "ticket_responses"),
    where("ticketId", "==", ticketId)
  );
  return onSnapshot(q, (snap) => {
    const items = snap.docs
      .map((d) => ({
        ...(d.data() as TicketResponse),
        responseId: (d.data() as TicketResponse).responseId || d.id,
      }))
      .sort((a, b) => (a.timestamp || 0) - (b.timestamp || 0));
    onData(items);
  });
}

export async function sendTicketResponse(
  ticketId: string,
  senderId: string,
  senderName: string,
  message: string
): Promise<void> {
  const db = getFirebaseDb();
  const responseId = crypto.randomUUID();
  const payload: TicketResponse = {
    responseId,
    ticketId,
    senderId,
    senderName,
    message: message.trim(),
    timestamp: Date.now(),
  };
  await setDoc(doc(db, "ticket_responses", responseId), payload);
}

export function observeAllFeedback(
  onData: (feedback: Feedback[]) => void,
  onError: (msg: string) => void
): () => void {
  const db = getFirebaseDb();
  const q = query(collection(db, "feedback"), orderBy("createdAt", "desc"));
  return onSnapshot(
    q,
    (snap) => {
      onData(
        snap.docs.map((d) => ({
          ...(d.data() as Feedback),
          feedbackId: (d.data() as Feedback).feedbackId || d.id,
        }))
      );
    },
    (err) => onError(err.message)
  );
}
