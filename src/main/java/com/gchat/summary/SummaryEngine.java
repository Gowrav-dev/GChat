package com.gchat.summary;

import com.gchat.mesh.Message;
import java.util.*;
import java.util.regex.Pattern;

public class SummaryEngine {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "i", "me", "my", "myself", "we", "our", "ours", "ourselves", "you", "your", "yours", "yourself",
            "yourselves", "he", "him", "his", "himself", "she", "her", "hers", "herself", "it", "its", "itself",
            "they", "them", "their", "theirs", "themselves", "what", "which", "who", "whom", "this", "that", "these",
            "those", "am", "is", "are", "was", "were", "be", "been", "being", "have", "has", "had", "having", "do",
            "does", "did", "doing", "a", "an", "the", "and", "but", "if", "or", "because", "as", "until", "while",
            "of", "at", "by", "for", "with", "about", "against", "between", "into", "through", "during", "before",
            "after", "above", "below", "to", "from", "up", "down", "in", "out", "on", "off", "over", "under", "again",
            "further", "then", "once", "here", "there", "when", "where", "why", "how", "all", "any", "both", "each",
            "few", "more", "most", "other", "some", "such", "no", "nor", "not", "only", "own", "same", "so", "than",
            "too", "very", "s", "t", "can", "will", "just", "don", "should", "now"
    ));

    /**
     * Generates a bulleted summary of a list of messages.
     * Selects the top N key messages based on TF-IDF scoring of the content.
     */
    public static String generateSummary(List<Message> messages, int topN) {
        if (messages == null || messages.isEmpty()) {
            return "No messages to summarize.";
        }

        // Filter text messages only
        List<Message> textMessages = new ArrayList<>();
        for (Message m : messages) {
            if (m.getType() == Message.Type.TEXT && m.getEncryptedPayload() != null && !m.getEncryptedPayload().isBlank()) {
                textMessages.add(m);
            }
        }

        if (textMessages.isEmpty()) {
            return "No text messages found in this channel.";
        }

        if (textMessages.size() <= topN) {
            // If there are fewer messages than topN, just return them all formatted
            StringBuilder sb = new StringBuilder("Key points:\n");
            for (Message m : textMessages) {
                sb.append(String.format("• **%s**: %s\n", m.getSenderName(), m.getEncryptedPayload().trim()));
            }
            return sb.toString();
        }

        // Tokenize and clean sentences (treating each message as a document/sentence)
        Map<Message, List<String>> messageWords = new HashMap<>();
        Map<String, Integer> termDocFrequency = new HashMap<>(); // How many messages contain each term

        for (Message m : textMessages) {
            List<String> cleanWords = tokenize(m.getEncryptedPayload());
            messageWords.put(m, cleanWords);

            // Calculate document frequency (presence of word in this message)
            Set<String> uniqueWords = new HashSet<>(cleanWords);
            for (String w : uniqueWords) {
                termDocFrequency.put(w, termDocFrequency.getOrDefault(w, 0) + 1);
            }
        }

        int totalDocs = textMessages.size();
        Map<Message, Double> messageScores = new HashMap<>();

        for (Message m : textMessages) {
            List<String> words = messageWords.get(m);
            if (words.isEmpty()) {
                messageScores.put(m, 0.0);
                continue;
            }

            // Word frequency in this specific message
            Map<String, Integer> wordCount = new HashMap<>();
            for (String w : words) {
                wordCount.put(w, wordCount.getOrDefault(w, 0) + 1);
            }

            double totalTFIDF = 0.0;
            for (String w : wordCount.keySet()) {
                double tf = (double) wordCount.get(w) / words.size();
                double idf = Math.log(1.0 + ((double) totalDocs / termDocFrequency.get(w)));
                totalTFIDF += tf * idf;
            }

            // Adjust score based on message length (prefer messages of medium length, punish extremely short ones)
            double lengthWeight = 1.0;
            if (words.size() < 4) {
                lengthWeight = 0.3; // penalize super short messages like "ok", "yes"
            }
            
            messageScores.put(m, totalTFIDF * lengthWeight);
        }

        // Rank messages by TF-IDF scores
        List<Message> rankedMessages = new ArrayList<>(textMessages);
        rankedMessages.sort((m1, m2) -> Double.compare(messageScores.get(m2), messageScores.get(m1)));

        // Select the top N messages, but sort them chronologically to preserve flow
        List<Message> summaryMessages = new ArrayList<>();
        for (int i = 0; i < Math.min(topN, rankedMessages.size()); i++) {
            summaryMessages.add(rankedMessages.get(i));
        }
        
        summaryMessages.sort(Comparator.comparingLong(Message::getTimestamp));

        StringBuilder summaryBuilder = new StringBuilder("Summary Rollup:\n");
        for (Message m : summaryMessages) {
            summaryBuilder.append(String.format("• **%s**: %s\n", m.getSenderName(), m.getEncryptedPayload().trim()));
        }

        return summaryBuilder.toString();
    }

    private static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null) return tokens;

        // Strip punctuation and split by spaces
        String clean = text.toLowerCase().replaceAll("[.,!?;:\"()¿¡'´`\\-]", " ");
        String[] split = clean.split("\\s+");
        for (String word : split) {
            if (!word.isBlank() && !STOP_WORDS.contains(word)) {
                tokens.add(word);
            }
        }
        return tokens;
    }
}
