package com.gchat.translate;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

public class TranslationEngine {

    // Cache of full phrase translations: Map<SourceLang_TargetLang, Map<Phrase, Translation>>
    private static final Map<String, Map<String, String>> phraseDictionary = new HashMap<>();
    
    // Cache of word-to-word translations: Map<SourceLang_TargetLang, Map<Word, Translation>>
    private static final Map<String, Map<String, String>> wordDictionary = new HashMap<>();

    static {
        initializeDictionaries();
    }

    private static void initializeDictionaries() {
        // --- 1. SPANISH <-> ENGLISH ---
        Map<String, String> esToEnPhrases = new HashMap<>();
        esToEnPhrases.put("hola amigo", "hello friend");
        esToEnPhrases.put("¿cómo estás?", "how are you?");
        esToEnPhrases.put("¿como estas?", "how are you?");
        esToEnPhrases.put("estoy bien gracias", "i am fine thank you");
        esToEnPhrases.put("¿dónde estás?", "where are you?");
        esToEnPhrases.put("¿donde estas?", "where are you?");
        esToEnPhrases.put("estoy fuera de línea", "i am offline");
        esToEnPhrases.put("por favor envía el archivo", "please send the file");
        esToEnPhrases.put("la red local está funcionando", "the local network is working");
        esToEnPhrases.put("¿puedes ver mi mensaje?", "can you see my message?");
        esToEnPhrases.put("sí, puedo verlo", "yes, i can see it");
        esToEnPhrases.put("¡hola a todos!", "hello everyone!");
        esToEnPhrases.put("bienvenido al chat mesh", "welcome to mesh chat");
        esToEnPhrases.put("buenas tardes", "good afternoon");
        esToEnPhrases.put("buenas noches", "good night");
        esToEnPhrases.put("hola amigo, ¿cómo estás hoy?", "hello friend, how are you today?");
        esToEnPhrases.put("el archivo fue enviado con éxito", "the file was sent successfully");
        phraseDictionary.put("es_en", esToEnPhrases);

        Map<String, String> esToEnWords = new HashMap<>();
        esToEnWords.put("hola", "hello");
        esToEnWords.put("amigo", "friend");
        esToEnWords.put("amigos", "friends");
        esToEnWords.put("cómo", "how");
        esToEnWords.put("como", "how");
        esToEnWords.put("estás", "are you");
        esToEnWords.put("estas", "are you");
        esToEnWords.put("bien", "well/good");
        esToEnWords.put("gracias", "thanks");
        esToEnWords.put("dónde", "where");
        esToEnWords.put("donde", "where");
        esToEnWords.put("estoy", "i am");
        esToEnWords.put("fuera", "outside/out");
        esToEnWords.put("línea", "line");
        esToEnWords.put("enviar", "send");
        esToEnWords.put("envía", "send");
        esToEnWords.put("archivo", "file");
        esToEnWords.put("red", "network");
        esToEnWords.put("local", "local");
        esToEnWords.put("funcionando", "working");
        esToEnWords.put("puedes", "you can");
        esToEnWords.put("ver", "see");
        esToEnWords.put("mensaje", "message");
        esToEnWords.put("sí", "yes");
        esToEnWords.put("si", "yes");
        esToEnWords.put("puedo", "i can");
        esToEnWords.put("verlo", "see it");
        esToEnWords.put("todos", "everyone");
        esToEnWords.put("bienvenido", "welcome");
        esToEnWords.put("chat", "chat");
        esToEnWords.put("exito", "success");
        esToEnWords.put("éxito", "success");
        esToEnWords.put("hoy", "today");
        wordDictionary.put("es_en", esToEnWords);

        // --- 2. FRENCH <-> ENGLISH ---
        Map<String, String> frToEnPhrases = new HashMap<>();
        frToEnPhrases.put("bonjour mon ami", "hello my friend");
        frToEnPhrases.put("comment ça va?", "how is it going?");
        frToEnPhrases.put("comment ca va?", "how is it going?");
        frToEnPhrases.put("je vais bien merci", "i am doing well thank you");
        frToEnPhrases.put("où es-tu?", "where are you?");
        frToEnPhrases.put("ou es tu?", "where are you?");
        frToEnPhrases.put("je suis hors ligne", "i am offline");
        frToEnPhrases.put("s'il vous plaît envoyez le fichier", "please send the file");
        frToEnPhrases.put("le réseau local fonctionne", "the local network is working");
        frToEnPhrases.put("pouvez-vous voir mon message?", "can you see my message?");
        frToEnPhrases.put("oui je peux le voir", "yes i can see it");
        frToEnPhrases.put("bonjour tout le monde", "hello everyone");
        frToEnPhrases.put("bienvenue sur le chat mesh", "welcome to mesh chat");
        phraseDictionary.put("fr_en", frToEnPhrases);

        Map<String, String> frToEnWords = new HashMap<>();
        frToEnWords.put("bonjour", "hello");
        frToEnWords.put("salut", "hi");
        frToEnWords.put("ami", "friend");
        frToEnWords.put("comment", "how");
        frToEnWords.put("va", "goes");
        frToEnWords.put("bien", "well");
        frToEnWords.put("merci", "thanks");
        frToEnWords.put("où", "where");
        frToEnWords.put("je", "i");
        frToEnWords.put("suis", "am");
        frToEnWords.put("hors", "off/out");
        frToEnWords.put("ligne", "line");
        frToEnWords.put("envoyez", "send");
        frToEnWords.put("fichier", "file");
        frToEnWords.put("réseau", "network");
        frToEnWords.put("fonctionne", "works");
        frToEnWords.put("pouvez", "can");
        frToEnWords.put("vous", "you");
        frToEnWords.put("voir", "see");
        frToEnWords.put("mon", "my");
        frToEnWords.put("message", "message");
        frToEnWords.put("oui", "yes");
        frToEnWords.put("peux", "can");
        frToEnWords.put("le", "the");
        frToEnWords.put("tout", "all/every");
        frToEnWords.put("monde", "world/everyone");
        frToEnWords.put("bienvenue", "welcome");
        wordDictionary.put("fr_en", frToEnWords);

        // --- 3. GERMAN <-> ENGLISH ---
        Map<String, String> deToEnPhrases = new HashMap<>();
        deToEnPhrases.put("hallo mein freund", "hello my friend");
        deToEnPhrases.put("wie geht es dir?", "how are you?");
        deToEnPhrases.put("mir geht es gut danke", "i am doing well thank you");
        deToEnPhrases.put("wo bist du?", "where are you?");
        deToEnPhrases.put("ich bin offline", "i am offline");
        deToEnPhrases.put("bitte senden sie die datei", "please send the file");
        deToEnPhrases.put("das lokale netzwerk funktioniert", "the local network works");
        deToEnPhrases.put("kannst du meine nachricht sehen?", "can you see my message?");
        deToEnPhrases.put("ja ich kann es sehen", "yes i can see it");
        deToEnPhrases.put("hallo allerseits", "hello everyone");
        deToEnPhrases.put("willkommen im mesh-chat", "welcome to mesh chat");
        deToEnPhrases.put("guten morgen mein freund, wie geht es dir?", "good morning my friend, how are you?");
        phraseDictionary.put("de_en", deToEnPhrases);

        Map<String, String> deToEnWords = new HashMap<>();
        deToEnWords.put("hallo", "hello");
        deToEnWords.put("mein", "my");
        deToEnWords.put("freund", "friend");
        deToEnWords.put("wie", "how");
        deToEnWords.put("geht", "goes");
        deToEnWords.put("dir", "you");
        deToEnWords.put("gut", "good");
        deToEnWords.put("danke", "thanks");
        deToEnWords.put("wo", "where");
        deToEnWords.put("bist", "are");
        deToEnWords.put("du", "you");
        deToEnWords.put("ich", "i");
        deToEnWords.put("bin", "am");
        deToEnWords.put("offline", "offline");
        deToEnWords.put("bitte", "please");
        deToEnWords.put("senden", "send");
        deToEnWords.put("datei", "file");
        deToEnWords.put("lokale", "local");
        deToEnWords.put("netzwerk", "network");
        deToEnWords.put("funktioniert", "works");
        deToEnWords.put("kannst", "can");
        deToEnWords.put("meine", "my");
        deToEnWords.put("nachricht", "message");
        deToEnWords.put("sehen", "see");
        deToEnWords.put("ja", "yes");
        deToEnWords.put("kann", "can");
        deToEnWords.put("es", "it");
        deToEnWords.put("willkommen", "welcome");
        deToEnWords.put("guten", "good");
        deToEnWords.put("morgen", "morning");
        wordDictionary.put("de_en", deToEnWords);

        // --- 4. JAPANESE <-> ENGLISH ---
        Map<String, String> jaToEnPhrases = new HashMap<>();
        jaToEnPhrases.put("こんにちは友よ", "hello friend");
        jaToEnPhrases.put("お元気ですか？", "how are you?");
        jaToEnPhrases.put("お元気ですか", "how are you?");
        jaToEnPhrases.put("元気ですありがとう", "i am fine thank you");
        jaToEnPhrases.put("どこにいますか？", "where are you?");
        jaToEnPhrases.put("オフラインです", "i am offline");
        jaToEnPhrases.put("ファイルを送信してください", "please send the file");
        jaToEnPhrases.put("ローカルネットワークが動作しています", "the local network is working");
        jaToEnPhrases.put("メッセージが見えますか？", "can you see the message?");
        jaToEnPhrases.put("はい見えます", "yes i can see it");
        jaToEnPhrases.put("皆さんこんにちは", "hello everyone");
        jaToEnPhrases.put("メッシュチャットへようこそ", "welcome to mesh chat");
        phraseDictionary.put("ja_en", jaToEnPhrases);

        Map<String, String> jaToEnWords = new HashMap<>();
        jaToEnWords.put("こんにちは", "hello");
        jaToEnWords.put("友よ", "friend");
        jaToEnWords.put("元気", "fine/healthy");
        jaToEnWords.put("ありがとう", "thank you");
        jaToEnWords.put("どこ", "where");
        jaToEnWords.put("オフライン", "offline");
        jaToEnWords.put("ファイル", "file");
        jaToEnWords.put("送信", "send");
        jaToEnWords.put("ください", "please");
        jaToEnWords.put("ローカル", "local");
        jaToEnWords.put("ネットワーク", "network");
        jaToEnWords.put("動作", "working");
        jaToEnWords.put("メッセージ", "message");
        jaToEnWords.put("見えますか", "can see?");
        jaToEnWords.put("はい", "yes");
        jaToEnWords.put("ようこそ", "welcome");
        wordDictionary.put("ja_en", jaToEnWords);
    }

    /**
     * Heuristically detects language from the message.
     * Returns "es", "fr", "de", "ja", or "en" (default).
     */
    public static String detectLanguage(String text) {
        if (text == null || text.isBlank()) {
            return "en";
        }
        
        String lowerText = text.toLowerCase();

        // 1. Check Japanese Unicode blocks (Hiragana/Katakana/Kanji)
        if (Pattern.compile("[\u3040-\u309F\u30A0-\u30FF\u4E00-\u9FAF]").matcher(text).find()) {
            return "ja";
        }

        // 2. Check Spanish features
        if (lowerText.contains("¿") || lowerText.contains("¡") || 
                lowerText.contains("hola") || lowerText.contains("gracias") || 
                lowerText.contains("amigo") || lowerText.contains("estoy") || 
                lowerText.contains("cómo estás") || lowerText.contains("buenos días")) {
            return "es";
        }

        // 3. Check French features
        if (lowerText.contains("bonjour") || lowerText.contains("salut") || 
                lowerText.contains("comment ça") || lowerText.contains("merci") || 
                lowerText.contains("s'il vous") || lowerText.contains("réseau") || 
                lowerText.contains("fichier")) {
            return "fr";
        }

        // 4. Check German features
        if (lowerText.contains("guten tag") || lowerText.contains("guten morgen") || 
                lowerText.contains("wie geht") || lowerText.contains("danke") || 
                lowerText.contains("hallo") || lowerText.contains("lokale") || 
                lowerText.contains("netzwerk") || lowerText.contains("datei")) {
            return "de";
        }

        return "en";
    }

    /**
     * Translates text from a detected source language to English.
     */
    public static String translateToEnglish(String text) {
        String lang = detectLanguage(text);
        if ("en".equals(lang)) {
            return text; // Already in English
        }

        String dictKey = lang + "_en";
        String normalizedText = text.trim().toLowerCase().replaceAll("[.,!?;:]", "");

        // 1. Check whole-phrase match first
        Map<String, String> phrases = phraseDictionary.get(dictKey);
        if (phrases != null) {
            // Check direct mapping
            if (phrases.containsKey(normalizedText)) {
                return capitalizeFirstLetter(phrases.get(normalizedText));
            }
            // Check substring mapping
            for (Map.Entry<String, String> entry : phrases.entrySet()) {
                if (normalizedText.contains(entry.getKey())) {
                    return capitalizeFirstLetter(entry.getValue());
                }
            }
        }

        // 2. Fall back to word-by-word tokenized translation
        Map<String, String> words = wordDictionary.get(dictKey);
        if (words == null) {
            return text; // No dictionary loaded
        }

        String[] tokens = text.split("(?<=\\b)|(?=\\b)|(?=[.,!?;:¿¡])");
        StringBuilder translation = new StringBuilder();
        
        for (String token : tokens) {
            String cleanToken = token.trim().toLowerCase();
            if (words.containsKey(cleanToken)) {
                translation.append(words.get(cleanToken));
            } else {
                translation.append(token); // Retain original if not in dictionary
            }
        }

        return capitalizeFirstLetter(translation.toString().trim().replaceAll("\\s+", " "));
    }

    private static String capitalizeFirstLetter(String original) {
        if (original == null || original.isEmpty()) {
            return original;
        }
        return original.substring(0, 1).toUpperCase() + original.substring(1);
    }
}
