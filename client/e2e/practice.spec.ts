import { expect, Page, test } from "@playwright/test";
import type { PracticeAttempt, Question } from "../src/api";
import { examples } from "../src/examples";
import { questionLessons } from "../src/questionLessons";

const first = "First, um, I used a repository because I wanted to test the service in isolation.";
const improved = "First, I used a repository to keep the data layer separate. As a result, our tests ran faster.";
const button = (page: Page, name: string) => page.getByRole("button", { name, exact: true });
const question = (page: Page) => page.getByRole("heading", { level: 1 });
const localNotesReady = (page: Page) => page.getByRole("status").filter({ hasText: "Local practice notes are ready." });

async function onboard(page: Page, voice = false) {
  await page.goto("/");
  await button(page, "Start as a new participant").click();
  await expect(page.getByLabel("Your answer")).toHaveCount(0);
  await page.getByLabel("Technologies").pressSequentially("Java, Spring, C++");
  await page.getByLabel("Practice goal").fill("Explain design choices and their trade-offs.");
  if (voice) await page.getByLabel("Speaking", { exact: true }).check();
  await button(page, "Save and choose a question").click();
  await expect(page.getByText(/Profile saved/)).toBeVisible();
}

async function start(page: Page, voice = false) {
  await onboard(page, voice);
  await button(page, "Start practice").click();
  await expect(page.getByText("What should I cover?")).toBeVisible();
}

async function record(page: Page) {
  await expect(button(page, "Start recording")).toHaveCount(0);
  await page.getByLabel(/I agree to microphone/).check();
  await button(page, "Start recording").click();
  await expect(page.getByRole("timer")).toContainText("Recording");
  await expect(page.getByRole("timer")).toContainText(/Recording · [1-9]/);
  await button(page, "Stop recording").click();
  await expect(page.getByLabel("Replay recording")).toBeVisible();
}

test.beforeEach(async ({ request }) => {
  const status = await (await request.get("/api/v1/system/status")).json();
  expect(status.pilotEnabled, "Use a disposable pilot API on 127.0.0.1:18080").toBe(true);
  expect(status.nvidiaConfigured, "Run browser tests without an external provider").toBe(false);
});

test("profile, library, saved draft, feedback, retry, next question and private history", async ({ page }) => {
  const catalog = page.waitForResponse("**/api/v1/questions");
  await onboard(page);
  const { items }: { items: Question[] } = await (await catalog).json();
  for (const { id } of items) {
    const lesson = questionLessons[id];
    expect(lesson, id).toBeDefined();
    expect(Object.values(lesson!).every(field => field.trim().length > 0), id).toBe(true);
    expect(examples[id], id).toBeTruthy();
  }
  await expect(page.getByRole("heading", { name: /Question library/ })).toContainText("34");
  await expect(page.getByLabel("Your answer")).toHaveCount(0);
  const recommended = page.locator(".hero h2");
  const original = await recommended.innerText();
  await button(page, "Another question").click();
  await expect(recommended).not.toHaveText(original);
  await page.getByLabel("Search questions").fill("dependency inversion");
  await page.getByLabel("Difficulty").selectOption("HARD");
  await expect(page.getByText("No questions match these filters.")).toBeVisible();
  await page.getByLabel("Difficulty").selectOption("MEDIUM");
  await button(page, "Start").click();
  const prompt = "Explain dependency inversion and give a Java example.";
  await expect(question(page)).toHaveText(prompt);
  const input = page.getByLabel("Your answer");
  await input.fill("too short");
  await expect(button(page, "Get feedback")).toBeDisabled();
  await input.fill(first);
  await page.reload();
  await button(page, "Resume practice").click();
  await expect(question(page)).toHaveText(prompt);
  await expect(input).toHaveValue(first);
  await button(page, "Get feedback").click();
  await expect(page.getByRole("heading", { name: "Local practice notes" })).toBeVisible();
  await expect(page.getByRole("region", { name: "Practice cards" })).toHaveCount(0);
  await expect(page.getByText("Mention testability")).toBeVisible();
  await expect(page.getByText(/a Java checkout service takes an OrderRepository/)).toBeVisible();
  await expect(page.getByText(/Listen for “um”/)).toBeVisible();
  await expect(page.getByText(first)).toBeVisible();
  await button(page, "Retry this question").click();
  await expect(input).toHaveValue("");
  await expect(question(page)).toHaveText(prompt);
  await input.fill(improved);
  await button(page, "Get feedback").click();
  await expect(page.getByText("Compared with your previous attempt")).toBeVisible();
  await expect(page.getByText(/left out these possible fillers/)).toBeVisible();
  await button(page, "Next question").click();
  await expect(input).toBeVisible();
  await expect(question(page)).not.toHaveText(prompt);
  await input.fill("For example, I would measure latency before changing the architecture.");
  await button(page, "Get feedback").click();
  await expect(localNotesReady(page)).toBeVisible();
  await page.reload();
  await button(page, "History").click();
  await expect(button(page, "View feedback")).toHaveCount(3);
  await button(page, "View feedback").last().click();
  await expect(page.getByText(first)).toBeVisible();
  await button(page, "Profile").click();
  await expect(page.getByLabel("Technologies")).toHaveValue("Java, Spring, C++");
  await page.getByLabel("Career role").selectOption("QA_ENGINEER");
  await button(page, "Save changes").click();
  await expect(page.getByText(/Profile updated/)).toBeVisible();
  page.once("dialog", d => d.accept());
  await button(page, "Profile").click();
  await button(page, "Switch participant").click();
  await button(page, "Start as a new participant").click();
  await expect(page.getByLabel("Technologies")).toHaveValue("");
  await page.getByLabel("Technologies").fill("React");
  await page.getByLabel("Practice goal").fill("Explain my project");
  await button(page, "Save and choose a question").click();
  await button(page, "History").click();
  await expect(page.getByText("No answers yet")).toBeVisible();
});

test("a timeout shows local notes and an explicit retry replaces them with AI coaching", async ({ page }) => {
  await page.route("**/api/v1/system/status", route =>
    route.fulfill({ json: { pilotEnabled: true, nvidiaConfigured: true } }));
  const requests: string[] = [];
  await page.route("**/sessions/*/feedback*", async route => {
    const url = new URL(route.request().url());
    requests.push(url.search);
    const response = await route.fetch();
    const attempt = await response.json();
    const feedback = JSON.parse(attempt.evaluationResultJson);
    if (url.searchParams.get("retryAi") === "true") {
      feedback.status = "COMPLETE";
      feedback.trace.modelVersion = "test-model";
      const score = { value: 4, rationale: "The example explains your choice." };
      feedback.result = {
        grammar: score, relevance: score, technicalCommunication: score, clarity: score,
        strengths: ["You explained isolation."], improvements: ["Name the trade-off."],
        improvedAnswer: "I used a repository to isolate the service in my tests.",
      };
    } else {
      feedback.status = "RETRYABLE_AI_UNAVAILABLE";
      feedback.failure = "TIMEOUT";
    }
    await route.fulfill({ response, json: { ...attempt, evaluationResultJson: JSON.stringify(feedback) } });
  });

  await start(page);
  await page.getByLabel("Your answer").fill(first);
  await button(page, "Get feedback").click();
  await expect(localNotesReady(page)).toBeVisible();
  await expect(page.getByText(/The AI coach took too long/)).toBeVisible();
  await expect(page.getByText(/Overall score/)).toHaveCount(0);
  expect(requests).toEqual([""]);
  await button(page, "Retry AI feedback").click();
  await expect(page.getByRole("status")).toContainText("AI coaching is ready.");
  await expect(page.getByText("Evaluated by test-model")).toBeVisible();
  await expect(page.getByText("Overall score · 4 / 5")).toBeVisible();
  await expect(page.getByRole("region", { name: "Practice cards" })).toHaveCount(0);
  await expect(page.getByText("I used a repository to isolate the service in my tests.")).toBeVisible();
  await expect(button(page, "Retry AI feedback")).toHaveCount(0);
  expect(requests).toEqual(["", "?retryAi=true"]);
  await button(page, "History").click();
  await expect(button(page, "View feedback")).toHaveCount(1);
});

function scoredAttempt(attempt: PracticeAttempt, values: [number, number, number, number], improvedAnswer: string) {
  const feedback = JSON.parse(attempt.evaluationResultJson!);
  const [grammar, clarity, relevance, technicalCommunication] = values;
  const score = (value: number) => ({ value, rationale: "A test explanation for this score." });
  feedback.status = "COMPLETE";
  feedback.trace.modelVersion = "test-model";
  feedback.result = {
    grammar: score(grammar), clarity: score(clarity), relevance: score(relevance),
    technicalCommunication: score(technicalCommunication), improvedAnswer,
    strengths: ["You used an example."], improvements: ["Explain your choice."],
  };
  return { ...attempt, evaluationResultJson: JSON.stringify(feedback) };
}

test("each low skill gets a targeted practice card, with no new evaluations in history", async ({ page }) => {
  const original = "Yesterday I use an interface to test my checkout service.";
  const revision = "Yesterday I used an interface to test my checkout service.";
  let evaluations = 0;
  await page.route("**/sessions/*/feedback*", async route => {
    evaluations++;
    const response = await route.fetch();
    await route.fulfill({ response, json: scoredAttempt(await response.json(), [1, 2, 2, 0], revision) });
  });
  await onboard(page);
  await page.getByLabel("Search questions").fill("dependency inversion");
  await button(page, "Start").click();
  await page.getByLabel("Your answer").fill(original);
  await button(page, "Get feedback").click();
  await expect(page.getByText("Overall score · 1.25 / 5")).toBeVisible();
  const cards = page.getByRole("region", { name: "Practice cards" });
  await expect(cards.getByRole("article")).toHaveCount(4);
  await page.getByRole("link", { name: "View practice cards" }).click();
  await expect(cards.getByRole("article").first()).toHaveAccessibleName("Technical communication practice");
  const concept = cards.getByRole("article", { name: "Technical communication practice" });
  await expect(concept.getByRole("heading", { name: "Dependency inversion" })).toBeVisible();
  await expect(concept.getByText(/Business rules and storage code/)).toBeVisible();
  const explanation = concept.getByText(/The test supplies a different implementation/);
  await expect(explanation).toBeHidden();
  await concept.getByText("Check your answer").press("Enter");
  await expect(explanation).toBeVisible();
  await page.getByRole("link", { name: "Practice grammar" }).click();
  const grammar = cards.getByRole("article", { name: "Grammar practice" });
  await expect(grammar).toBeInViewport();
  await expect(grammar.getByText(original)).toBeVisible();
  await expect(grammar).toContainText(revision);
  await expect(grammar.locator("mark")).toHaveText("used");
  const clarity = cards.getByRole("article", { name: "Clarity practice" });
  await expect(clarity.getByRole("listitem")).toHaveCount(3);
  await expect(clarity).toContainText("I keep business rules independent of storage.");
  const relevance = cards.getByRole("article", { name: "Relevance practice" });
  await expect(relevance).toContainText("Name the interface");
  const checkpoint = relevance.getByRole("checkbox", { name: "Mention testability" });
  await checkpoint.check();
  await expect(checkpoint).toBeChecked();

  await page.route("**/sessions/history", async route => {
    const response = await route.fetch();
    const [attempt] = await response.json();
    await route.fulfill({ response, json: [scoredAttempt(attempt, [1, 2, 2, 0], revision)] });
  });
  await page.reload();
  await button(page, "History").click();
  await button(page, "View feedback").click();
  await expect(cards.getByRole("article")).toHaveCount(4);
  await expect(checkpoint).not.toBeChecked();
  expect(evaluations).toBe(1);
});

test("a 2 gets its own card above a competent average, while 3 and higher do not", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 760 });
  await page.route("**/sessions/*/feedback", async route => {
    const response = await route.fetch();
    await route.fulfill({ response, json: scoredAttempt(await response.json(), [5, 3, 5, 2], improved) });
  });
  await onboard(page);
  await page.getByLabel("Search questions").fill("idempotency");
  await button(page, "Start").click();
  await page.getByLabel("Your answer").fill("I would check the payment before trying to charge the same user again.");
  await button(page, "Get feedback").click();
  await expect(page.getByText("Overall score · 3.75 / 5")).toBeVisible();
  const cards = page.getByRole("region", { name: "Practice cards" });
  await expect(cards.getByRole("article")).toHaveCount(1);
  await expect(cards.getByRole("heading", { name: "Idempotency" })).toBeVisible();
  await expect(page.getByRole("link", { name: "Practice clarity" })).toHaveCount(0);
  await cards.getByText("Check your answer").click();
  await expect(cards.getByText(/Reuse the original key/)).toBeVisible();
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
});

test("a voice card labels an unchanged rewrite as example practice instead of claiming a correction", async ({ page }) => {
  await page.route("**/sessions/*/feedback", async route => {
    const response = await route.fetch();
    const attempt = await response.json();
    await route.fulfill({ response, json: scoredAttempt(attempt, [2, 3, 4, 5], attempt.answerText) });
  });
  await start(page, true);
  await record(page);
  await page.getByLabel("Approved transcript").fill(first);
  await button(page, "Approve transcript and get feedback").click();
  const grammar = page.getByRole("article", { name: "Grammar practice" });
  await expect(grammar.getByText("Your transcript")).toBeVisible();
  await expect(grammar.getByText(first)).toHaveCount(1);
  await expect(grammar.getByText("Example phrasing")).toBeVisible();
  await expect(grammar.locator("mark")).toHaveCount(0);
  await expect(page.getByLabel("Replay recording")).toBeVisible();
});

test("failed catalog and feedback requests recover without a second submission", async ({ page }) => {
  await page.route("**/api/v1/questions", route => route.fulfill({status: 500, json: {code: "INTERNAL_ERROR"}}));
  await onboard(page);
  await expect(page.getByRole("alert")).toContainText("Questions couldn’t load.");
  await page.unroute("**/api/v1/questions");
  await button(page, "Try again").click();
  await button(page, "Start practice").click();
  await page.getByLabel("Your answer").fill(first);
  await page.route("**/answers", route => route.abort(), { times: 1 });
  await button(page, "Get feedback").click();
  await expect(page.getByRole("alert")).toContainText("lost the connection");
  await expect(page.getByLabel("Your answer")).toHaveValue(first);
  await page.route("**/feedback", route => route.abort(), { times: 1 });
  await button(page, "Get feedback").click();
  await expect(page.getByText("Answer saved", {exact:true})).toBeVisible();
  await page.reload();
  await button(page, "History").click();
  await button(page, "Open answer").click();
  await button(page, "Get saved answer feedback").click();
  await expect(localNotesReady(page)).toBeVisible();
  await button(page, "History").click();
  await expect(button(page, "View feedback")).toHaveCount(1);
});

test("voice recording works without live recognition, supports playback and typed retry", async ({ page }) => {
  await page.addInitScript(() => {
    Object.defineProperty(window, "SpeechRecognition", { value: undefined });
    Object.defineProperty(window, "webkitSpeechRecognition", { value: undefined });
  });
  await start(page, true);
  await record(page);
  await expect(page.getByText(/No speech text/)).toBeVisible();
  await page.getByText("Optional audio format check").click();
  await button(page, "Upload for validation").click();
  await expect(page.getByText(/Audio format verified/)).toBeVisible();
  await page.getByLabel("Approved transcript").fill(first);
  await button(page, "Approve transcript and get feedback").click();
  await expect(localNotesReady(page)).toBeVisible();
  await expect(page.getByText("Your approved transcript")).toBeVisible();
  await expect(page.getByText(first)).toBeVisible();
  await expect(page.getByLabel("Replay recording")).toBeVisible();
  await button(page, "Delete recording").click();
  await expect(page.getByLabel("Replay recording")).toHaveCount(0);
  await button(page, "Retry this question").click();
  await button(page, "Switch to typing").click();
  await page.getByLabel("Your answer").fill(improved);
  await button(page, "Get feedback").click();
  await expect(page.getByText(/Only the answer text/)).toBeVisible();
});

test("a late speech result cannot overwrite an edited transcript", async ({ page }) => {
  await page.addInitScript(() => {
    class Speech {
      onresult!: (event: unknown) => void;
      start() {
        this.onresult({ results: [[{ transcript: "This is my original transcript." }]] });
        window.addEventListener("lateSpeech", () => {
          this.onresult({ results: [[{ transcript: "Final automatic transcript" }]] });
        }, { once: true });
      }
      stop() {}
      abort() {}
    }
    Object.defineProperty(window, "SpeechRecognition", { value: Speech });
  });
  await start(page, true);
  await record(page);
  await expect(page.getByLabel("Approved transcript")).toHaveValue("This is my original transcript.");
  await page.getByLabel("Approved transcript").fill(improved);
  await page.evaluate(() => window.dispatchEvent(new Event("lateSpeech")));
  await expect(page.getByLabel("Approved transcript")).toHaveValue(improved);
  await button(page, "Approve transcript and get feedback").click();
  await expect(page.getByText(improved)).toBeVisible();
});

test("denied permission on mobile leaves typed practice available", async ({ page }) => {
  await page.setViewportSize({ width: 360, height: 780 });
  await page.addInitScript(() => {
    navigator.mediaDevices.getUserMedia = () => Promise.reject(new DOMException("Denied", "NotAllowedError"));
  });
  await start(page);
  await page.getByLabel("Your answer").fill(first);
  await button(page, "Speak").click();
  await page.getByLabel(/I agree to microphone/).check();
  await button(page, "Start recording").click();
  await expect(page.getByText(/permission was denied/)).toBeVisible();
  await button(page, "Switch to typing").click();
  await expect(page.getByLabel("Your answer")).toHaveValue(first);
  await expect(page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).resolves.toBe(true);
});

test("restore requires the participant's action and saves the reviewed profile only", async ({ page }) => {
  let reads = 0;
  await page.route("**/pilot/previous-profile", async route => {
    reads += 1;
    expect(route.request().method()).toBe("GET");
    expect(Boolean(route.request().headers().authorization)).toBe(true);
    await route.fulfill({json: {
      careerRole: "FRONTEND_ENGINEER", seniority: "SENIOR", technologies: ["React", "CSS"],
      englishLevel: "B2", goals: "Discuss frontend performance", preferredPracticeMode: "TYPED",
    }});
  });
  await page.goto("/");
  await button(page, "Start as a new participant").click();
  await expect(page.getByLabel("Technologies")).toBeVisible();
  await page.reload();
  await expect(button(page, "Restore previous profile")).toBeVisible();
  expect(reads).toBe(0);
  await button(page, "Restore previous profile").click();
  await expect(page.getByLabel("Technologies")).toHaveValue("React, CSS");
  await page.getByLabel("Practice goal").fill("Discuss a React project");
  await button(page, "Save and choose a question").click();
  await expect(button(page, "Start practice")).toBeVisible();
  await page.reload();
  await button(page, "Profile").click();
  await expect(page.getByLabel("Practice goal")).toHaveValue("Discuss a React project");
  expect(reads).toBe(1);
});

test("cancelling a pending permission request releases the delayed microphone stream", async ({ page }) => {
  await page.addInitScript(() => {
    navigator.mediaDevices.getUserMedia = () => new Promise(resolve => {
      window.addEventListener("allowMic", () => resolve({
        getTracks: () => [{ stop: () => document.body.dataset.stopped = "yes" }],
      } as unknown as MediaStream), { once: true });
    });
  });
  await start(page, true);
  await page.getByLabel(/I agree to microphone/).check();
  await button(page, "Start recording").click();
  await button(page, "Cancel recording").click();
  await page.evaluate(() => window.dispatchEvent(new Event("allowMic")));
  await expect(page.locator("body")).toHaveAttribute("data-stopped", "yes");
  await expect(button(page, "Start recording")).toBeVisible();
  await expect(page.getByRole("timer")).toHaveCount(0);
});

test("a lost answer response recovers the stored attempt on an explicit retry", async ({ page }) => {
  await start(page);
  await page.route("**/answers", async route => {
    expect((await route.fetch()).status()).toBe(200);
    await route.abort();
  }, { times: 1 });
  await page.getByLabel("Your answer").fill(first);
  await button(page, "Get feedback").click();
  await expect(page.getByRole("alert")).toBeVisible();
  await button(page, "Get feedback").click();
  await expect(localNotesReady(page)).toBeVisible();
  await page.reload();
  await button(page, "History").click();
  await expect(button(page, "View feedback")).toHaveCount(1);
});
