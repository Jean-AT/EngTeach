package com.engteach.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public record PracticeNotes(
        int wordCount,
        int sentenceCount,
        List<String> fillerPhrases,
        boolean hasStructure,
        List<String> observations,
        List<String> improvements,
        String outline,
        List<String> checkpoints) {

    private static final DeterministicTextAnalyzer ANALYZER =
            new DeterministicTextAnalyzer(new DeterministicTextAnalyzer.Thresholds(3));
    private static final Pattern REASON =
            Pattern.compile("(?i)\\b(because|since|so that|therefore|to avoid|instead of|in order to)\\b");
    private static final Pattern EXAMPLE = Pattern.compile(
            "(?i)\\b(for example|for instance|such as|in my|on my|when I|we used|I used|I built|I worked)\\b");
    private static final Pattern IMPACT = Pattern.compile(
            "(?i)\\b(result|reduced|saved|improved|increased|led to|learned|enabled|prevented)\\b|[0-9]+%");

    static PracticeNotes analyze(EvaluationPromptTemplate.EvaluationInput input, String guidance) {
        String answer = input.answer();
        var signals = ANALYZER.analyze(answer, List.of());
        var observations = new ArrayList<String>();
        var improvements = new ArrayList<String>();
        boolean behavioral = input.category().equalsIgnoreCase("BEHAVIORAL");
        boolean design = input.category().equalsIgnoreCase("DESIGN");
        if (signals.wordCount() == 0) {
            improvements.add("Use English words to explain your idea. Start with a short sentence in your own words.");
        }
        if (signals.hasObviousStructure()) {
            observations.add("You used a transition to guide the interviewer through your explanation.");
        }
        if (signals.wordCount() > 30 && signals.sentenceCount() == 1) {
            improvements.add("Your answer runs to " + signals.wordCount()
                    + " words in one sentence. Split the decision and the result into separate sentences.");
        }
        if (!signals.fillerPhrases().isEmpty()) {
            improvements.add("Listen for “" + String.join("”, “", signals.fillerPhrases())
                    + "”. If you use these to fill a pause, try the sentence without them.");
        }
        if (Pattern.compile("\\bi\\b").matcher(answer).find()) {
            improvements.add("Capitalize the first-person pronoun “I” in written English.");
        }
        var example = EXAMPLE.matcher(answer);
        if (example.find()) {
            observations.add("“" + example.group() + "” introduces a concrete example.");
        } else if (signals.wordCount() < 25) {
            improvements.add(
                    "Expand your " + signals.wordCount() + "-word answer with one example from a project or a class.");
        }
        var link = (behavioral ? IMPACT : REASON).matcher(answer);
        if (link.find()) {
            observations.add("“" + link.group() + "” signals "
                    + (behavioral ? "an outcome or lesson." : "the reasoning behind your choice."));
        } else {
            improvements.add(
                    behavioral
                            ? "Close with an observable outcome or a lesson. Try “As a result, we …”"
                            : "Make your reasoning explicit. Try “I would choose … because …” and name a trade-off.");
        }
        if (observations.isEmpty()) {
            observations.add("You wrote " + signals.wordCount() + " words across " + signals.sentenceCount()
                    + (signals.sentenceCount() == 1 ? " sentence." : " sentences."));
        }
        improvements.add(guidance);
        String outline = behavioral
                ? "In my last project, … My role was … I decided to … As a result, …"
                : design
                        ? "The main constraint is … I would compare … with … I would choose … because … The trade-off is …"
                        : "The main idea is … For example, … This works because … One limitation is …";
        return new PracticeNotes(
                signals.wordCount(),
                signals.sentenceCount(),
                signals.fillerPhrases(),
                signals.hasObviousStructure(),
                observations,
                improvements,
                outline,
                input.expectedCompetencies());
    }
}
