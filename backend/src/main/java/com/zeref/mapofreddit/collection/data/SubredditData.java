package com.zeref.mapofreddit.collection.data;

import java.util.Arrays;
import java.util.List;

public class SubredditData {

    /**
     * Get popular subreddits for comprehensive collection
     */
    public static List<String> getPopularSubredditsForCollection() {
        return Arrays.asList(
                // Programming & Technology
                "programming", "javascript", "python", "java", "webdev", "reactjs", "vuejs", "angular", "nodejs",
                "golang", "rust", "cpp", "csharp", "php", "ruby", "swift", "kotlin", "scala", "r", "matlab",
                "sql", "docker", "kubernetes", "aws", "azure", "gcp", "devops", "git", "linux", "windows",

                // Gaming
                "gaming", "pcgaming", "ps5", "xboxone", "nintendo", "steam", "epicgames", "minecraft",
                "fortnite", "valorant", "csgo", "dota2", "leagueoflegends", "overwatch", "apexlegends",
                "pubg", "cod", "fifa", "nba2k", "rocketleague", "stardewvalley", "terraria", "factorio",

                // Technology & Science
                "technology", "science", "space", "physics", "chemistry", "biology", "math", "engineering",
                "robotics", "ai", "machinelearning", "datascience", "cybersecurity", "privacy",
                "cryptocurrency", "blockchain", "bitcoin", "ethereum", "teslamotors", "spacex", "nasa",

                // Entertainment
                "movies", "television", "music", "books", "anime", "manga", "netflix", "disneyplus", "hbo",
                "marvel", "dc", "starwars", "startrek", "gameofthrones", "breakingbad", "strangerthings",
                "rickandmorty", "southpark", "simpsons",

                // News & Politics
                "news", "worldnews", "politics", "europe", "canada", "australia", "ukpolitics", "economics",
                "business", "finance", "investing", "wallstreetbets", "stocks", "elonmusk", "tesla",

                // Lifestyle
                "fitness", "running", "weightlifting", "yoga", "cycling", "swimming", "food", "cooking",
                "recipes", "baking", "grilling", "vegetarian", "vegan", "travel", "backpacking",
                "digitalnomad", "solotravel", "photography", "art", "design", "architecture", "fashion",

                // Education
                "learnprogramming", "learnpython", "learnjavascript", "learnjava", "history", "philosophy",
                "psychology", "sociology", "literature", "writing", "languagelearning", "esl", "college",
                "university", "gradschool", "phd", "academia");
    }

    public static List<String> getPopularSubredditsForCollection2() {
        return Arrays.asList(
                // Programming & Technology
                "programming", "javascript");
    }

}
