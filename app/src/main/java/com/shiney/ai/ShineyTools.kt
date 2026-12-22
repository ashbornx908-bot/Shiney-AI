package com.shiney.ai

import org.json.JSONArray
import org.json.JSONObject

object ShineyTools {

    // Valid Gemini FunctionDeclaration Schema Type enum values
    private const val TYPE_STRING = "STRING"
    private const val TYPE_OBJECT = "OBJECT"
    private const val TYPE_INTEGER = "INTEGER"
    private const val TYPE_NUMBER = "NUMBER"
    private const val TYPE_BOOLEAN = "BOOLEAN"
    private const val TYPE_ARRAY = "ARRAY"

    fun declarations(): JSONArray = JSONArray()
        .put(
            declaration(
                "open_app",
                "Open an installed app by visible name or package name (for example WhatsApp, Settings, YouTube, Camera, Chrome).",
                parameters(
                    properties(
                        "app_name" to prop(TYPE_STRING, "App name or package name.")
                    )
                ),
                listOf("app_name")
            )
        )
        .put(
            declaration(
                "open_website",
                "Open a website or URL in the default browser.",
                parameters(
                    properties(
                        "url" to prop(TYPE_STRING, "URL or domain, for example example.com.")
                    )
                ),
                listOf("url")
            )
        )
        .put(
            declaration(
                "web_search",
                "Search Google for any query.",
                parameters(
                    properties(
                        "query" to prop(TYPE_STRING, "Search query.")
                    )
                ),
                listOf("query")
            )
        )
        .put(
            declaration(
                "search_youtube",
                "Open YouTube search results for a query.",
                parameters(
                    properties(
                        "query" to prop(TYPE_STRING, "YouTube search query.")
                    )
                ),
                listOf("query")
            )
        )
        .put(
            declaration(
                "read_screen",
                "Read visible text, buttons, input fields and other UI elements on the current screen.",
                parameters(),
                emptyList()
            )
        )
        .put(
            declaration(
                "click_text",
                "Tap a button, link, or text by its visible label or content description.",
                parameters(
                    properties(
                        "text" to prop(TYPE_STRING, "Text or content description to tap.")
                    )
                ),
                listOf("text")
            )
        )
        .put(
            declaration(
                "type_text",
                "Type text into the focused input field or the first editable field on screen.",
                parameters(
                    properties(
                        "text" to prop(TYPE_STRING, "Text to type.")
                    )
                ),
                listOf("text")
            )
        )
        .put(
            declaration(
                "scroll_screen",
                "Scroll the current screen up or down.",
                parameters(
                    properties(
                        "direction" to prop(TYPE_STRING, "Direction: up or down.")
                    )
                ),
                listOf("direction")
            )
        )
        .put(
            declaration(
                "press_back",
                "Press the Android Back button.",
                parameters(),
                emptyList()
            )
        )
        .put(
            declaration(
                "press_home",
                "Press the Android Home button.",
                parameters(),
                emptyList()
            )
        )
        .put(
            declaration(
                "take_screenshot",
                "Capture a screenshot using the accessibility service.",
                parameters(),
                emptyList()
            )
        )
        .put(
            declaration(
                "tap_at",
                "Tap at exact screen coordinates (x, y). Fallback for WebView, Canvas, games or custom UIs where accessibility nodes are missing. Coordinates are in screen pixels.",
                parameters(
                    properties(
                        "x" to prop(TYPE_INTEGER, "X coordinate in screen pixels."),
                        "y" to prop(TYPE_INTEGER, "Y coordinate in screen pixels.")
                    )
                ),
                listOf("x", "y")
            )
        )
        .put(
            declaration(
                "swipe_to",
                "Swipe from one screen coordinate to another. Fallback for scrollable content where accessibility scroll nodes are missing. Coordinates are in screen pixels.",
                parameters(
                    properties(
                        "x1" to prop(TYPE_INTEGER, "Start X coordinate in screen pixels."),
                        "y1" to prop(TYPE_INTEGER, "Start Y coordinate in screen pixels."),
                        "x2" to prop(TYPE_INTEGER, "End X coordinate in screen pixels."),
                        "y2" to prop(TYPE_INTEGER, "End Y coordinate in screen pixels.")
                    )
                ),
                listOf("x1", "y1", "x2", "y2")
            )
        )
        .put(
            declaration(
                "read_nodes",
                "Dump all visible clickable/editable accessibility nodes with text, content description, resource ID and center (x,y) bounds. Useful for discovering screen elements when text-based search fails.",
                parameters(),
                emptyList()
            )
        )

    /** Builds a Schema property node with a proper Type enum value, never raw strings. */
    private fun prop(type: String, description: String): JSONObject =
        JSONObject()
            .put("type", type)
            .put("description", description)

    /** Builds a properties JSONObject from name -> schema pairs. */
    private fun properties(vararg pairs: Pair<String, JSONObject>): JSONObject =
        JSONObject().apply { pairs.forEach { (k, v) -> put(k, v) } }

    /** Builds the parameters Schema object: { type: "OBJECT", properties: {...}, required: [...] } */
    private fun parameters(properties: JSONObject = JSONObject()): JSONObject =
        JSONObject()
            .put("type", TYPE_OBJECT)
            .put("properties", properties)

    /** Builds a single FunctionDeclaration matching the generativelanguage v1beta schema. */
    private fun declaration(
        name: String,
        description: String,
        properties: JSONObject,
        required: List<String>
    ): JSONObject {
        val obj = JSONObject()
            .put("name", name)
            .put("description", description)
        if (properties.length() > 0) {
            val parametersObj = JSONObject()
                .put("type", TYPE_OBJECT)
                .put("properties", properties)
            if (required.isNotEmpty()) {
                parametersObj.put("required", JSONArray(required))
            }
            obj.put("parameters", parametersObj)
        }
        return obj
    }
}
