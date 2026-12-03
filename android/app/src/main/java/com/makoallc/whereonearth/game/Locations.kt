package com.makoallc.whereonearth.game

import kotlin.random.Random

/**
 * Location pool v1: a curated seed list of places with reliable official
 * Street View coverage, spread across continents.
 *
 * Coordinates are street-level spots at or near the named place; at game
 * start each one is snapped to the nearest panorama, so small offsets from
 * the exact landmark are fine. Growing/curating this pool is issue #3 —
 * the scoring location stays the pool coordinate, so entries must be
 * places whose panorama sits essentially at the pin.
 */
object Locations {

    val pool: List<GameLocation> = listOf(
        GameLocation("Eiffel Tower, Paris", "France", 48.85837, 2.29448),
        GameLocation("Times Square, New York", "United States", 40.75800, -73.98554),
        GameLocation("Sydney Opera House", "Australia", -33.85678, 151.21530),
        GameLocation("Big Ben, London", "United Kingdom", 51.50073, -0.12463),
        GameLocation("Shibuya Crossing, Tokyo", "Japan", 35.65948, 139.70055),
        GameLocation("Colosseum, Rome", "Italy", 41.89021, 12.49223),
        GameLocation("Golden Gate Bridge, San Francisco", "United States", 37.81993, -122.47826),
        GameLocation("Copacabana, Rio de Janeiro", "Brazil", -22.97111, -43.18222),
        GameLocation("V&A Waterfront, Cape Town", "South Africa", -33.90356, 18.42065),
        GameLocation("Red Square, Moscow", "Russia", 55.75393, 37.62080),
        GameLocation("Burj Khalifa, Dubai", "United Arab Emirates", 25.19720, 55.27438),
        GameLocation("Waikiki, Honolulu", "United States", 21.27930, -157.82919),
        GameLocation("Harpa Concert Hall, Reykjavik", "Iceland", 64.15020, -21.93275),
        GameLocation("Kenyatta Avenue, Nairobi", "Kenya", -1.28640, 36.81720),
        GameLocation("Gateway of India, Mumbai", "India", 18.92198, 72.83466),
        GameLocation("Marina Bay, Singapore", "Singapore", 1.28340, 103.86074),
        GameLocation("Sagrada Familia, Barcelona", "Spain", 41.40363, 2.17436),
        GameLocation("Brandenburg Gate, Berlin", "Germany", 52.51627, 13.37770),
        GameLocation("CN Tower, Toronto", "Canada", 43.64257, -79.38709),
        GameLocation("Obelisco, Buenos Aires", "Argentina", -34.60374, -58.38159),
        GameLocation("Pyramids of Giza", "Egypt", 29.97923, 31.13420),
        GameLocation("Acropolis, Athens", "Greece", 37.97153, 23.72673),
        GameLocation("Gamla Stan, Stockholm", "Sweden", 59.32512, 18.06858),
        GameLocation("Herengracht, Amsterdam", "Netherlands", 52.36757, 4.90414),
        GameLocation("Victoria Harbour, Hong Kong", "Hong Kong", 22.29300, 114.16931),
        GameLocation("Gyeongbokgung, Seoul", "South Korea", 37.57962, 126.97704),
        GameLocation("Zocalo, Mexico City", "Mexico", 19.43261, -99.13321),
        GameLocation("Plaza Mayor, Lima", "Peru", -12.04637, -77.04279),
        GameLocation("Sky Tower, Auckland", "New Zealand", -36.84846, 174.76333),
        GameLocation("Millennium Park, Chicago", "United States", 41.88255, -87.62256),
    )

    /**
     * Picks [count] distinct locations for one game, in play order.
     * Sampling is without replacement, so a game never repeats a place.
     */
    fun sample(count: Int, random: Random = Random.Default): List<GameLocation> {
        require(count in 1..pool.size) { "count must be between 1 and ${pool.size}" }
        return pool.shuffled(random).take(count)
    }
}
