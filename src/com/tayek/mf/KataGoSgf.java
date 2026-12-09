package com.tayek.mf;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class KataGoSgf {
    static boolean containsAnalysis(GameNode root) {
        var pending = new java.util.ArrayDeque<GameNode>();
        pending.push(root);
        while (!pending.isEmpty()) {
            GameNode node = pending.pop();
            if (read(node).isPresent()) return true;
            pending.addAll(node.children());
        }
        return false;
    }

    static Optional<KataGoAnalysis> read(GameNode node) {
        if (node == null) return Optional.empty();
        List<String> values = node.property("MFKA");
        if (values.size() != 2 || !values.getFirst().equals("1")) return Optional.empty();
        try {
            return Optional.of(KataGoAnalysis.fromJson(values.get(1)));
        } catch (RuntimeException ex) {
            return Optional.empty();
        }
    }

    static List<SgfProperty> annotate(GameNode node, KataGoAnalysis analysis, int size) {
        List<SgfProperty> properties = new ArrayList<>();
        List<String> circles = new ArrayList<>(node.property("CR"));
        circles.removeAll(node.property("MFKR"));
        List<String> added = new ArrayList<>();
        for (var spot : KataGoHeatmap.candidates(analysis, size, size)) {
            String point = "" + (char) ('a' + spot.x()) + (char) ('a' + spot.y());
            if (!circles.contains(point)) { circles.add(point); added.add(point); }
        }
        String comment = String.join("\n\n", node.property("C"));
        List<String> previous = node.property("MFKT");
        if (previous.size() == 1 && comment.endsWith(previous.getFirst()))
            comment = comment.substring(0, comment.length() - previous.getFirst().length());
        String generated = (comment.isEmpty() ? "" : "\n\n") + describe(analysis);
        for (SgfProperty property : node.properties())
            if (!List.of("C", "CR", "MFKA", "MFKT", "MFKR").contains(property.id()))
                properties.add(property);
        properties.add(new SgfProperty("C", List.of(comment + generated)));
        if (!circles.isEmpty()) properties.add(new SgfProperty("CR", circles));
        properties.add(new SgfProperty("MFKA", List.of("1", analysis.toJson())));
        properties.add(new SgfProperty("MFKT", List.of(generated)));
        if (!added.isEmpty()) properties.add(new SgfProperty("MFKR", added));
        return List.copyOf(properties);
    }

    static String describe(KataGoAnalysis analysis) {
        StringBuilder text = new StringBuilder(String.format(Locale.ROOT,
                "KataGo analysis (%d visits)\nBlack win rate: %.1f%%    Black score lead: %+.2f\n",
                analysis.visits(), analysis.blackWinRate() * 100, analysis.blackScoreLead()));
        text.append("Move     Black win%  Score lead  Visits  Variation\n");
        for (var move : analysis.moves().subList(0, Math.min(10, analysis.moves().size())))
            text.append(String.format(Locale.ROOT, "%-8s %8.1f%% %10.2f %7d  %s\n",
                    move.move(), move.blackWinRate() * 100, move.blackScoreLead(),
                    move.visits(), String.join(" ", move.variation())));
        return text.toString();
    }

    private KataGoSgf() { }
}
