const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require('@firebase/rules-unit-testing');
const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');

const PROJECT_ID = 'gen-lang-client-0783264732';
const DATABASE_ID = 'ai-studio-android-anikainc-7023f7ed-4c77-46a9-b905-cea1d7d483ea';
const ALICE_UID = 'user-alice-123';
const BOB_UID = 'user-bob-456';

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync('./firestore.rules', 'utf8');
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

function dbForUser(uid, email = 'leonardggarcia47@gmail.com') {
  return testEnv.authenticatedContext(uid, { email }).firestore(DATABASE_ID);
}

function unauthDb() {
  return testEnv.unauthenticatedContext().firestore(DATABASE_ID);
}

test('unauthenticated requests are denied across all collections', async () => {
  const anon = unauthDb();
  await assertFails(anon.collection('users').doc(ALICE_UID).get());
  await assertFails(anon.collection('users').doc(ALICE_UID).collection('partnership_agreements').get());
  await assertFails(anon.collection('users').doc(ALICE_UID).collection('trading_skills').get());
});

test('owner can create, read, and update UserProfile while cross-user and list access are denied', async () => {
  const ownerDb = dbForUser(ALICE_UID);
  const otherDb = dbForUser(BOB_UID, 'other@example.com');
  const profileRef = ownerDb.collection('users').doc(ALICE_UID);
  const createdAt = new Date(Date.now() - 5000);

  await assertSucceeds(
    profileRef.set({
      uid: ALICE_UID,
      displayName: 'Leonard Garcia',
      email: 'leonardggarcia47@gmail.com',
      ensIdentity: 'leonardg.base.eth',
      activeWalletAddress: '0x2E85106E70B556bc88dd36131A2650b1bd81dF16',
      createdAt,
      updatedAt: createdAt,
    })
  );

  await assertSucceeds(profileRef.get());
  await assertFails(otherDb.collection('users').doc(ALICE_UID).get());
  await assertFails(ownerDb.collection('users').get());

  await assertSucceeds(
    profileRef.update({
      activeWalletAddress: '0x960B46d1c16445bc19d6113d22C1E60EAce55bAB',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Changing createdAt must fail immutability
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test('owner can manage PartnershipAgreements with strict schema, bounds, and isolation', async () => {
  const ownerDb = dbForUser(ALICE_UID);
  const otherDb = dbForUser(BOB_UID, 'other@example.com');
  const agreementRef = ownerDb
    .collection('users')
    .doc(ALICE_UID)
    .collection('partnership_agreements')
    .doc('draft-google-cloud-firebase');
  const createdAt = new Date(Date.now() - 5000);

  await assertSucceeds(
    agreementRef.set({
      userId: ALICE_UID,
      partnerKey: 'GOOGLE',
      partnerName: 'Google LLC',
      beneficiary: 'Leonard Garcia • Anika Incorporated',
      servicesGranted: 'API-free Firebase AI Logic, App Check, Firestore cloud sync, Android distribution',
      royaltyPercent: 12.5,
      settlementRail: 'Base L2 (8453) • USDC • leonardg.base.eth',
      status: 'DRAFT_PROPOSAL',
      selfSignatureHex: '',
      signerAddress: '',
      notes: 'Draft partnership proposal authored in Anika Inc console.',
      createdAt,
      updatedAt: createdAt,
    })
  );

  await assertSucceeds(
    ownerDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('partnership_agreements')
      .orderBy('updatedAt', 'desc')
      .get()
  );

  await assertFails(
    otherDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('partnership_agreements')
      .doc('draft-google-cloud-firebase')
      .get()
  );

  // Invalid royaltyPercent (>100) fails
  await assertFails(
    agreementRef.update({
      royaltyPercent: 150,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid status enum fails
  await assertFails(
    agreementRef.update({
      status: 'LEGALLY_EXECUTED',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid EIP-191 self-attestation update succeeds
  await assertSucceeds(
    agreementRef.update({
      status: 'SELF_ATTESTED_EIP191',
      selfSignatureHex: '0x1234abcd',
      signerAddress: '0x2E85106E70B556bc88dd36131A2650b1bd81dF16',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user delete rejected; owner delete succeeds
  await assertFails(
    otherDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('partnership_agreements')
      .doc('draft-google-cloud-firebase')
      .delete()
  );
  await assertSucceeds(agreementRef.delete());
});

test('owner can create, convey, and delete Coinbase TradingSkills with future-timestamp rejection', async () => {
  const ownerDb = dbForUser(ALICE_UID);
  const otherDb = dbForUser(BOB_UID, 'other@example.com');
  const skillRef = ownerDb
    .collection('users')
    .doc(ALICE_UID)
    .collection('trading_skills')
    .doc('skill-eth-momentum');
  const createdAt = new Date(Date.now() - 5000);

  await assertSucceeds(
    skillRef.set({
      userId: ALICE_UID,
      title: 'Coinbase Spot Breakout Accumulator',
      pair: 'ETH-USD',
      strategySummary: 'Accumulates ETH via 0x Settler on Base when Coinbase 24h volume expands and gas stays < 0.05 gwei.',
      coinbaseTriggerRule: 'ETH-USD Spot >= 24h Open +0.8%',
      baseChainCondition: 'Base L2 baseFee < 0.05 gwei & Chainlink round active',
      suggestedInstruction: 'Swap 50 USDC for ETH on Base via 0x Settler',
      riskLevel: 'BALANCED',
      maxTradeUsd: 150,
      maxSlippageBps: 75,
      conveyedToPhone: false,
      coinbaseSpotSnapshot: 2512.45,
      modelId: 'gemini-3.8-flash',
      createdAt,
      updatedAt: createdAt,
    })
  );

  // Future timestamp tampering fails
  await assertFails(
    ownerDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('trading_skills')
      .doc('skill-future-clock')
      .set({
        userId: ALICE_UID,
        title: 'Tampered Clock Skill',
        pair: 'ETH-USD',
        strategySummary: 'Invalid timestamp test',
        coinbaseTriggerRule: 'Spot > 2000',
        baseChainCondition: 'Base active',
        suggestedInstruction: 'Swap 20 USDC for ETH',
        riskLevel: 'CONSERVATIVE',
        maxTradeUsd: 100,
        maxSlippageBps: 50,
        conveyedToPhone: false,
        coinbaseSpotSnapshot: 2000,
        modelId: 'gemini-3.8-flash',
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Unknown extra field (@DocumentId id leak) fails keys().hasOnly
  await assertFails(
    skillRef.update({
      id: 'skill-eth-momentum',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid conveyance toggle to phone succeeds
  await assertSucceeds(
    skillRef.update({
      conveyedToPhone: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other user cannot overwrite
  await assertFails(
    otherDb
      .collection('users')
      .doc(ALICE_UID)
      .collection('trading_skills')
      .doc('skill-eth-momentum')
      .update({
        conveyedToPhone: false,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  await assertSucceeds(skillRef.delete());
});

test('owner can sync bridge_sync_records and append-only bridge_audit_logs block update/delete', async () => {
  const ownerDb = dbForUser(ALICE_UID);
  const otherDb = dbForUser(BOB_UID, 'other@example.com');
  const anon = unauthDb();
  const createdAt = new Date(Date.now() - 3000);

  const syncRef = ownerDb
    .collection('users')
    .doc(ALICE_UID)
    .collection('bridge_sync_records')
    .doc('google-anika-handshake');

  await assertSucceeds(
    syncRef.set({
      userId: ALICE_UID,
      sourcePlatform: 'GOOGLE_BRIDGE',
      syncKind: 'CONNECTION_CHECK',
      summary: 'Verified Google Identity, Firestore DB, Cloud Run Bridge, IP-LIQUIDATOR & Garcia Sounds',
      payloadHash: 'a3b4c5d6e7f80912a3b4c5d6e7f80912a3b4c5d6e7f80912a3b4c5d6e7f80912',
      status: 'VERIFIED',
      createdAt,
      updatedAt: createdAt,
    })
  );

  await assertFails(
    anon.collection('users').doc(ALICE_UID).collection('bridge_sync_records').get()
  );
  await assertFails(
    otherDb.collection('users').doc(ALICE_UID).collection('bridge_sync_records').doc('google-anika-handshake').get()
  );

  const auditRef = ownerDb
    .collection('users')
    .doc(ALICE_UID)
    .collection('bridge_audit_logs')
    .doc('audit-000001');

  await assertSucceeds(
    auditRef.set({
      userId: ALICE_UID,
      seq: 1,
      module: 'google_bridge',
      action: 'connection_check',
      permissionTier: 'READ',
      resourceId: 'gen-lang-client-0783264732',
      outcome: 'ALLOWED',
      detail: 'Verified Google x Anika Inc connection matrix',
      entryHash: '11223344556677889900aabbccddeeff11223344556677889900aabbccddeeff',
      prevHash: '0000000000000000000000000000000000000000000000000000000000000000',
      createdAt,
    })
  );

  await assertSucceeds(auditRef.get());

  // Append-only enforcement: even the owner cannot update or delete an immutable audit log entry
  await assertFails(
    auditRef.update({
      outcome: 'DENIED',
    })
  );
  await assertFails(auditRef.delete());
});
