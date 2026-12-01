const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_reforma_123";
const BOB_UID = "bob_reforma_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all Reforma Pro collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const collections = [
    "settings",
    "clients",
    "services",
    "categories",
    "quotes",
    "workOrders",
    "photos",
    "payments",
    "receivables",
    "expenses",
    "appointments",
  ];

  for (const col of collections) {
    await assertFails(
      unauthDb.collection("users").doc(ALICE_UID).collection(col).get()
    );
  }

  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .set({
        userId: ALICE_UID,
        fullName: "João Silva",
        createdAt: pastTime(),
        updatedAt: pastTime(),
      })
  );
});

test("Cross-user isolation: Bob cannot read, write, or delete Alice's records", async () => {
  const created = pastTime(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .set({
        userId: ALICE_UID,
        fullName: "Maria Oliveira",
        phone: "11999999999",
        createdAt: created,
        updatedAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("clients").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .update({ fullName: "Invadido", updatedAt: pastTime() })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .delete()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_2")
      .set({
        userId: BOB_UID,
        fullName: "Tentativa",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Clients & CompanyProfile: create, partial update, ghost field & immutable field guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("company")
      .set({
        userId: ALICE_UID,
        companyName: "Reforma Pro Engenharia",
        phone: "1133334444",
        whatsapp: "5511999998888",
        email: "contato@reformapro.com.br",
        documentNumber: "12.345.678/0001-90",
        address: "Av. Paulista, 1000",
        defaultTerms: "Validade de 15 dias.",
        nextQuoteSeq: 1,
        nextWorkOrderSeq: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .set({
        userId: ALICE_UID,
        fullName: "Carlos Souza",
        documentNumber: "123.456.789-00",
        phone: "11988887777",
        whatsapp: "5511988887777",
        email: "carlos@email.com",
        cep: "01310-100",
        street: "Rua das Flores",
        number: "120",
        complement: "Apto 42",
        neighborhood: "Centro",
        city: "São Paulo",
        state: "SP",
        notes: "Preferência por contato via WhatsApp",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .update({
        phone: "11977776666",
        updatedAt: pastTime(1000),
      })
  );

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_2")
      .set({
        userId: ALICE_UID,
        fullName: "Fantasma",
        id: "cli_2",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_1")
      .update({
        createdAt: pastTime(500),
        updatedAt: pastTime(500),
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("clients")
      .doc("cli_3")
      .set({
        userId: ALICE_UID,
        fullName: "Futuro",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );
});

test("Services, Categories, Quotes & WorkOrders: valid Kotlin-mirrored payloads and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_1")
      .set({
        userId: ALICE_UID,
        name: "Drywall e Gesso",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("services")
      .doc("srv_1")
      .set({
        userId: ALICE_UID,
        name: "Assentamento de Porcelanato",
        category: "Assentamento de pisos",
        description: "Assentamento com argamassa ACIII e niveladores.",
        unit: "Metro quadrado",
        defaultLaborPrice: 85.0,
        estimatedMaterialPrice: 45.0,
        estimatedDuration: "1 dia a cada 15m²",
        notes: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("qt_1")
      .set({
        userId: ALICE_UID,
        quoteNumber: "ORC-0001",
        clientId: "cli_1",
        clientName: "Carlos Souza",
        clientPhone: "11988887777",
        clientWhatsapp: "5511988887777",
        serviceAddress: "Rua das Flores, 120",
        issueDateMillis: Date.now() - 5000,
        validUntilMillis: Date.now() + 86400000 * 15,
        title: "Reforma do Banheiro",
        generalDescription: "Reforma completa com impermeabilização.",
        materialResponsibility: "PARCIAL",
        items: [
          {
            stageName: "ETAPA 1 - PREPARAÇÃO",
            serviceName: "Retirada de revestimentos",
            description: "Demolição e ensacamento",
            unit: "Metro quadrado",
            quantity: 18.0,
            laborUnitPrice: 40.0,
            materialUnitPrice: 0.0,
            totalPrice: 720.0,
            orderIndex: 0,
          },
        ],
        laborTotal: 720.0,
        materialTotal: 0.0,
        subtotal: 720.0,
        discount: 20.0,
        additions: 0.0,
        totalAmount: 700.0,
        estimatedDeadline: "7 dias úteis",
        paymentMethod: "50% entrada + 50% entrega",
        notes: "",
        warranty: "12 meses de garantia na mão de obra",
        status: "ENVIADO",
        templateFlag: false,
        templateName: "",
        convertedWorkOrderId: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject invalid quote status
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quotes")
      .doc("qt_1")
      .update({ status: "INVALIDO", updatedAt: pastTime() })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workOrders")
      .doc("wo_1")
      .set({
        userId: ALICE_UID,
        orderNumber: "OBRA-0001",
        clientId: "cli_1",
        clientName: "Carlos Souza",
        clientPhone: "11988887777",
        clientWhatsapp: "5511988887777",
        address: "Rua das Flores, 120",
        quoteId: "qt_1",
        quoteNumber: "ORC-0001",
        title: "Reforma do Banheiro",
        description: "Execução conforme orçamento ORC-0001",
        scheduledDateMillis: Date.now(),
        startDateMillis: Date.now(),
        expectedEndDateMillis: Date.now() + 86400000 * 7,
        completedDateMillis: 0,
        responsibleName: "João Pedreiro",
        teamMembers: "João, Marcos",
        materialsUsed: "Argamassa ACIII, manta líquida",
        contractedValue: 700.0,
        status: "EM_ANDAMENTO",
        stages: [
          { id: "st_1", name: "Demolição", completed: true, notes: "" },
          { id: "st_2", name: "Impermeabilização", completed: false, notes: "" },
        ],
        progressPercent: 50,
        notes: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject progress > 100
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workOrders")
      .doc("wo_1")
      .update({ progressPercent: 120, updatedAt: pastTime() })
  );
});

test("Photos, Payments, Receivables, Expenses, and Appointments succeed with valid payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("photos")
      .doc("ph_1")
      .set({
        userId: ALICE_UID,
        workOrderId: "wo_1",
        workOrderTitle: "Reforma do Banheiro",
        clientId: "cli_1",
        clientName: "Carlos Souza",
        stage: "ANTES",
        localPath: "/data/user/0/app/files/reforma_photos/1.jpg",
        description: "Parede antes da demolição",
        capturedAtMillis: Date.now() - 2000,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("payments")
      .doc("pay_1")
      .set({
        userId: ALICE_UID,
        clientId: "cli_1",
        clientName: "Carlos Souza",
        workOrderId: "wo_1",
        workOrderTitle: "Reforma do Banheiro",
        receivableId: "rec_1",
        amount: 350.0,
        dateMillis: Date.now() - 2000,
        paymentMethod: "PIX",
        description: "Entrada 50%",
        status: "RECEBIDO",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("receivables")
      .doc("rec_1")
      .set({
        userId: ALICE_UID,
        clientId: "cli_1",
        clientName: "Carlos Souza",
        workOrderId: "wo_1",
        workOrderTitle: "Reforma do Banheiro",
        description: "Saldo Reforma do Banheiro",
        contractedAmount: 700.0,
        downPayment: 350.0,
        installmentCount: 2,
        installmentValue: 175.0,
        paidAmount: 350.0,
        dueDateMillis: Date.now() + 86400000 * 15,
        status: "PARCIALMENTE_PAGO",
        installments: [
          {
            number: 1,
            amount: 175.0,
            dueDateMillis: Date.now() + 86400000 * 15,
            paidAmount: 0.0,
            status: "PENDENTE",
          },
          {
            number: 2,
            amount: 175.0,
            dueDateMillis: Date.now() + 86400000 * 30,
            paidAmount: 0.0,
            status: "PENDENTE",
          },
        ],
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .set({
        userId: ALICE_UID,
        workOrderId: "wo_1",
        workOrderTitle: "Reforma do Banheiro",
        category: "COMPRA_MATERIAIS",
        description: "Argamassa e rejunte",
        supplier: "Casa do Construtor",
        amount: 145.5,
        dateMillis: Date.now() - 2000,
        paymentMethod: "CARTAO",
        notes: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("appointments")
      .doc("apt_1")
      .set({
        userId: ALICE_UID,
        clientId: "cli_1",
        clientName: "Carlos Souza",
        clientPhone: "11988887777",
        workOrderId: "wo_1",
        title: "Visita técnica para medição",
        type: "VISITA_TECNICA",
        address: "Rua das Flores, 120",
        dateTimeMillis: Date.now() + 86400000,
        notes: "Levar trena laser",
        status: "AGENDADO",
        createdAt: created,
        updatedAt: created,
      })
  );

  // List queries succeed on user-scoped subcollections
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quotes").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workOrders").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appointments").get()
  );
});
