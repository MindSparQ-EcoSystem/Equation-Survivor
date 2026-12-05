const fs = require('node:fs');
const { describe, it, before, after, beforeEach } = require('node:test');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  getDocs,
  serverTimestamp,
} = require('firebase/firestore');

const PROJECT_ID = 'equation-survivor-test';
const DB_ID = 'ai-studio-android-equation-2a318f01-9355-4f64-9cba-167708065c5b';
const [EMU_HOST, EMU_PORT] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');

let testEnv;

function validUserProfile(uid) {
  return {
    userId: uid,
    displayName: 'Bhim Hero',
    email: `${uid}@gmail.com`,
    photoUrl: '',
    totalCoins: 250,
    equippedArmorId: 'iron_vest',
    ownedArmorIds: ['cloth_tunic', 'iron_vest'],
    unlockedCharacterIds: ['hero_bhim'],
    unlockedWorldIds: ['world_1'],
    permanentUpgradeLevels: { max_hp: 2 },
    totalKills: 120,
    totalVictories: 3,
    voiceLanguage: 'BILINGUAL',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function validCoopRoom(hostUid) {
  return {
    hostUid,
    hostName: 'Host Bhim',
    memberUids: [hostUid],
    status: 'WAITING',
    worldId: 'world_1',
    stageNumber: 1,
    stageSeed: 4242,
    bossName: 'Alley Warlord',
    bossHp: 600,
    bossMaxHp: 600,
    bossDefeated: false,
    hostKills: 0,
    guestKills: 0,
    hostCoins: 0,
    guestCoins: 0,
    hostX: 0,
    hostY: 0,
    hostHp: 140,
    hostMaxHp: 140,
    hostFacingRight: true,
    hostArmorId: 'cloth_tunic',
    guestX: 60,
    guestY: 0,
    guestHp: 140,
    guestMaxHp: 140,
    guestFacingRight: true,
    guestArmorId: 'cloth_tunic',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
}

function validVoiceMessage(senderUid, memberUids) {
  return {
    senderUid,
    senderName: 'Bhim',
    memberUids,
    kind: 'QUICK_CALL',
    text: 'बोसलाई मार!',
    audioBase64: '',
    sampleRate: 8000,
    createdAt: serverTimestamp(),
  };
}

describe('Equation Survivor Firestore Security Rules', () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: EMU_HOST,
        port: Number(EMU_PORT),
        rules: fs.readFileSync('firestore.rules', 'utf8'),
      },
    });
  });

  after(async () => {
    await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  it('denies unauthenticated access to users and coop_rooms', async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore(DB_ID);
    await assertFails(getDoc(doc(anonDb, 'users', 'alice')));
    await assertFails(setDoc(doc(anonDb, 'users', 'alice'), validUserProfile('alice')));
    await assertFails(getDoc(doc(anonDb, 'coop_rooms', 'HIM482')));
  });

  it('enforces user profile ownership and schema validation', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore(DB_ID);
    const bobDb = testEnv.authenticatedContext('bob').firestore(DB_ID);

    // Owner create & read succeeds
    await assertSucceeds(setDoc(doc(aliceDb, 'users', 'alice'), validUserProfile('alice')));
    await assertSucceeds(getDoc(doc(aliceDb, 'users', 'alice')));

    // Owner update with valid language succeeds
    await assertSucceeds(updateDoc(doc(aliceDb, 'users', 'alice'), {
      totalCoins: 500,
      voiceLanguage: 'NEPALI',
      updatedAt: serverTimestamp(),
    }));

    // Invalid language fails
    await assertFails(updateDoc(doc(aliceDb, 'users', 'alice'), {
      voiceLanguage: 'KLINGON',
      updatedAt: serverTimestamp(),
    }));

    // Cross-user read & write fails
    await assertFails(getDoc(doc(bobDb, 'users', 'alice')));
    await assertFails(updateDoc(doc(bobDb, 'users', 'alice'), { totalCoins: 999999 }));
  });

  it('allows host create, friend join, shared boss damage, and denies outsider tampering', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore(DB_ID);
    const bobDb = testEnv.authenticatedContext('bob').firestore(DB_ID);
    const eveDb = testEnv.authenticatedContext('eve').firestore(DB_ID);

    // Host creates 6-char room
    await assertSucceeds(setDoc(doc(aliceDb, 'coop_rooms', 'HIM482'), validCoopRoom('alice')));

    // Invalid room code fails
    await assertFails(setDoc(doc(aliceDb, 'coop_rooms', 'bad'), validCoopRoom('alice')));

    // Friend inspects waiting room and joins cleanly
    await assertSucceeds(getDoc(doc(bobDb, 'coop_rooms', 'HIM482')));
    await assertSucceeds(updateDoc(doc(bobDb, 'coop_rooms', 'HIM482'), {
      guestUid: 'bob',
      guestName: 'Friend Bob',
      memberUids: ['alice', 'bob'],
      guestArmorId: 'iron_vest',
      guestHp: 180,
      guestMaxHp: 180,
      updatedAt: serverTimestamp(),
    }));

    // Outsider Eve can no longer read or modify the full 2-player room
    await assertFails(getDoc(doc(eveDb, 'coop_rooms', 'HIM482')));
    await assertFails(updateDoc(doc(eveDb, 'coop_rooms', 'HIM482'), {
      bossHp: 0,
      updatedAt: serverTimestamp(),
    }));

    // Host starts game and updates host kills/position
    await assertSucceeds(updateDoc(doc(aliceDb, 'coop_rooms', 'HIM482'), {
      status: 'PLAYING',
      hostKills: 12,
      hostX: 120.5,
      hostY: -40.2,
      bossHp: 420,
      updatedAt: serverTimestamp(),
    }));

    // Guest updates guest kills/position and damages shared boss
    await assertSucceeds(updateDoc(doc(bobDb, 'coop_rooms', 'HIM482'), {
      guestKills: 9,
      guestX: 150.0,
      guestY: -20.0,
      bossHp: 210,
      updatedAt: serverTimestamp(),
    }));

    // Guest cannot hijack hostKills or hostUid
    await assertFails(updateDoc(doc(bobDb, 'coop_rooms', 'HIM482'), {
      hostKills: 0,
      updatedAt: serverTimestamp(),
    }));

    // Member list query works for member, fails for unscoped query
    await assertSucceeds(
      getDocs(query(collection(aliceDb, 'coop_rooms'), where('memberUids', 'array-contains', 'alice')))
    );
    await assertFails(getDocs(collection(eveDb, 'coop_rooms')));

    // Host can delete room, guest cannot
    await assertFails(deleteDoc(doc(bobDb, 'coop_rooms', 'HIM482')));
    await assertSucceeds(deleteDoc(doc(aliceDb, 'coop_rooms', 'HIM482')));
  });

  it('allows room members to exchange voice messages and blocks outsiders', async () => {
    const aliceDb = testEnv.authenticatedContext('alice').firestore(DB_ID);
    const bobDb = testEnv.authenticatedContext('bob').firestore(DB_ID);
    const eveDb = testEnv.authenticatedContext('eve').firestore(DB_ID);

    const msgRef = doc(aliceDb, 'coop_rooms', 'HIM482', 'voice_messages', 'msg1');
    await assertSucceeds(setDoc(msgRef, validVoiceMessage('alice', ['alice', 'bob'])));

    // Bob can list voice messages where he is a member
    await assertSucceeds(
      getDocs(
        query(
          collection(bobDb, 'coop_rooms', 'HIM482', 'voice_messages'),
          where('memberUids', 'array-contains', 'bob')
        )
      )
    );

    // Eve cannot spoof alice or read voice messages
    await assertFails(
      setDoc(
        doc(eveDb, 'coop_rooms', 'HIM482', 'voice_messages', 'msg2'),
        validVoiceMessage('alice', ['alice', 'eve'])
      )
    );
    await assertFails(getDoc(doc(eveDb, 'coop_rooms', 'HIM482', 'voice_messages', 'msg1')));
  });
});
