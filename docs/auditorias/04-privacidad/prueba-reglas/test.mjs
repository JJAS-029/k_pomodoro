import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { readFileSync } from 'node:fs';
import { doc, getDoc, getDocs, setDoc, updateDoc, deleteDoc, collection, serverTimestamp, Timestamp, writeBatch, runTransaction } from 'firebase/firestore';

const env = await initializeTestEnvironment({ projectId: 'demo-lab', firestore: { rules: readFileSync('../../../../android/firebase/firestore.rules', 'utf8'), host: '127.0.0.1', port: 8089 } });
const dbs = {}; const db = uid => (dbs[uid] ??= env.authenticatedContext(uid).firestore());
const anon = env.unauthenticatedContext().firestore();
let ok = 0, bad = 0;
async function t(name, p) { try { await p; ok++; console.log('ok  ', name); } catch (e) { bad++; console.log('FAIL', name, e.message?.slice(0, 160)); } }
const days = n => Timestamp.fromMillis(Date.now() + n * 864e5);

const plan = { totalHours: 2, workMinutes: 25, shortBreakMinutes: 5, longBreakMinutes: 15, pomodorosUntilLong: 4 };
const room = { host: 'alice', hostName: 'Ali', createdAt: Date.now(), ...plan, startedAt: 0, pausedAt: 0, pausedTotal: 0 };
const member = { nickname: 'Ali', avatar: 3, status: 'WAITING', updatedAt: Date.now() };

// --- Salas ---
await t('room create (1.12, sin expiresAt)', assertSucceeds(setDoc(doc(db('alice'), 'studyRooms/ABCDEF'), room)));
await t('room create con expiresAt', assertSucceeds(setDoc(doc(db('alice'), 'studyRooms/GHJKMN'), { ...room, expiresAt: days(2) })));
await t('room create expiresAt lejano', assertFails(setDoc(doc(db('alice'), 'studyRooms/PQRSTU'), { ...room, expiresAt: days(90) })));
await t('room create tipo raro', assertFails(setDoc(doc(db('alice'), 'studyRooms/PQRSTV'), { ...room, startedAt: 'x' })));
await t('room create rango raro', assertFails(setDoc(doc(db('alice'), 'studyRooms/PQRSTW'), { ...room, workMinutes: 0 })));
await t('room get por código', assertSucceeds(getDoc(doc(db('bob'), 'studyRooms/ABCDEF'))));
await t('room list prohibido', assertFails(getDocs(collection(db('bob'), 'studyRooms'))));
await t('room sin sesión', assertFails(getDoc(doc(anon, 'studyRooms/ABCDEF'))));
await t('room update host', assertSucceeds(updateDoc(doc(db('alice'), 'studyRooms/ABCDEF'), { startedAt: Date.now(), pausedAt: 0, pausedTotal: 0 })));
await t('room update tipo raro', assertFails(updateDoc(doc(db('alice'), 'studyRooms/ABCDEF'), { startedAt: 'x' })));
await t('room update invitado', assertFails(updateDoc(doc(db('bob'), 'studyRooms/ABCDEF'), { pausedAt: 1 })));
await t('member create (1.12)', assertSucceeds(setDoc(doc(db('alice'), 'studyRooms/ABCDEF/members/alice'), member)));
await t('member create bob con expiresAt', assertSucceeds(setDoc(doc(db('bob'), 'studyRooms/ABCDEF/members/bob'), { ...member, nickname: 'Bob', expiresAt: days(2) })));
await t('member create carol', assertSucceeds(setDoc(doc(db('carol'), 'studyRooms/ABCDEF/members/carol'), { ...member, nickname: 'Car' })));
await t('member updatedAt raro', assertFails(updateDoc(doc(db('bob'), 'studyRooms/ABCDEF/members/bob'), { updatedAt: 'x' })));
await t('member latido', assertSucceeds(updateDoc(doc(db('bob'), 'studyRooms/ABCDEF/members/bob'), { updatedAt: Date.now() })));
await t('member ajeno', assertFails(setDoc(doc(db('bob'), 'studyRooms/ABCDEF/members/alice'), member)));
await t('members list con código', assertSucceeds(getDocs(collection(db('dave'), 'studyRooms/ABCDEF/members'))));
await t('carol sale sola', assertSucceeds(deleteDoc(doc(db('carol'), 'studyRooms/ABCDEF/members/carol'))));
{
  const b = writeBatch(db('alice'));
  b.delete(doc(db('alice'), 'studyRooms/ABCDEF/members/alice'));
  b.delete(doc(db('alice'), 'studyRooms/ABCDEF/members/bob'));
  b.delete(doc(db('alice'), 'studyRooms/ABCDEF'));
  await t('host cierra en lote con filas ajenas', assertSucceeds(b.commit()));
}
await t('invitado borra su fila tras cierre', assertSucceeds(deleteDoc(doc(db('bob'), 'studyRooms/ABCDEF/members/bob'))));
{
  // Sala ya borrada (TTL): el lote del anfitrión falla, la fila propia sí se borra
  const b = writeBatch(db('alice'));
  b.delete(doc(db('alice'), 'studyRooms/ZZZZZZ/members/alice'));
  b.delete(doc(db('alice'), 'studyRooms/ZZZZZZ'));
  await t('lote sobre sala inexistente falla', assertFails(b.commit()));
  await t('fila propia sin sala', assertSucceeds(deleteDoc(doc(db('alice'), 'studyRooms/ZZZZZZ/members/alice'))));
}

// --- Ligas ---
const gid = '2026-W52_3_0';
async function claim(uid, id) {
  const fs = db(uid), ref = doc(fs, 'leagueGroups', id);
  return runTransaction(fs, async tx => {
    const s = await tx.get(ref);
    if (!s.exists()) tx.set(ref, { week: id.split('_')[0], tier: Number(id.split('_')[1]), count: 1 });
    else tx.update(ref, { count: s.data().count + 1 });
  });
}
await t('claimSeat crea grupo', assertSucceeds(claim('alice', gid)));
await t('claimSeat sube contador', assertSucceeds(claim('bob', gid)));
await t('grupo id raro', assertFails(setDoc(doc(db('eve'), 'leagueGroups/hola'), { week: 'hola', tier: 1, count: 1 })));
await t('grupo week no coincide', assertFails(setDoc(doc(db('eve'), 'leagueGroups/2026-W52_4_0'), { week: '2027-W01', tier: 4, count: 1 })));
await t('grupo tier no coincide', assertFails(setDoc(doc(db('eve'), 'leagueGroups/2026-W52_4_1'), { week: '2026-W52', tier: 5, count: 1 })));
await t('grupo contador +2', assertFails(updateDoc(doc(db('eve'), 'leagueGroups', gid), { count: 4 })));
await t('grupos list prohibido', assertFails(getDocs(collection(db('eve'), 'leagueGroups'))));
const lm = { nickname: 'Ali', avatar: 2, xp: 10, updatedAt: serverTimestamp() };
await t('league member (1.12)', assertSucceeds(setDoc(doc(db('alice'), `leagueGroups/${gid}/members/alice`), lm)));
await t('league member con expiresAt', assertSucceeds(setDoc(doc(db('bob'), `leagueGroups/${gid}/members/bob`), { ...lm, nickname: 'Bob', expiresAt: days(28) })));
await t('league member updatedAt inventado', assertFails(setDoc(doc(db('eve'), `leagueGroups/${gid}/members/eve`), { ...lm, updatedAt: 'x'.repeat(1000) })));
await t('league member grupo inexistente', assertFails(setDoc(doc(db('eve'), 'leagueGroups/2026-W52_9_7/members/eve'), lm)));
await t('publishXp', assertSucceeds(updateDoc(doc(db('alice'), `leagueGroups/${gid}/members/alice`), { xp: 50, updatedAt: serverTimestamp() })));
await t('miembro lee su grupo', assertSucceeds(getDocs(collection(db('alice'), `leagueGroups/${gid}/members`))));
await t('extraño no lee el grupo', assertFails(getDocs(collection(db('eve'), `leagueGroups/${gid}/members`))));
await t('extraño no lee una fila', assertFails(getDoc(doc(db('eve'), `leagueGroups/${gid}/members/alice`))));
await t('sale de la liga', assertSucceeds(deleteDoc(doc(db('bob'), `leagueGroups/${gid}/members/bob`))));
await t('borrar fila inexistente', assertSucceeds(deleteDoc(doc(db('bob'), 'leagueGroups/2026-W51_3_0/members/bob'))));

// --- Usuarios ---
await t('users propio', assertSucceeds(setDoc(doc(db('alice'), 'users/alice'), { league: {} }, { merge: true })));
await t('users ajeno', assertFails(getDoc(doc(db('bob'), 'users/alice'))));

console.log(`\n${ok} ok, ${bad} fallos`);
await env.cleanup();
process.exit(bad ? 1 : 0);
