package com.ronansat.mobile.util

/**
 * Runtime tour of Kotlin language features, shown on the About screen.
 * Syllabus: Ch1 Kotlin basics
 * Syllabus: Ch2 Kotlin functions
 * Syllabus: Ch3 Classes and objects
 */
object KotlinBasics {

    data class Concept(
        val chapter: Int,
        val title: String,
        val code: String,
        val output: String,
    )

    /**
     * Builds every concept by running real code, so the shown output is always computed.
     * Syllabus: Ch1 Kotlin basics
     */
    fun describe(): List<Concept> {
        val concepts = mutableListOf<Concept>()

        val base = 10
        var total = base
        total += 5
        concepts += Concept(
            chapter = 1,
            title = "val and var",
            code = "val base = 10\nvar total = base\ntotal += 5",
            output = "total = $total, base = $base",
        )

        val nickname: String? = null
        val fallback = nickname ?: "guest"
        val nicknameLength = nickname?.let { it.length } ?: 0
        concepts += Concept(
            chapter = 1,
            title = "Null safety",
            code = "val nickname: String? = null\nnickname ?: \"guest\"\nnickname?.let { it.length } ?: 0",
            output = "fallback = $fallback, length = $nicknameLength",
        )

        val score = 87
        val grade = when (score) {
            in 90..100 -> "A"
            in 80..89 -> "B"
            in 70..79 -> "C"
            else -> "F"
        }
        concepts += Concept(
            chapter = 1,
            title = "when with ranges",
            code = "when (score) {\n    in 90..100 -> \"A\"\n    in 80..89 -> \"B\"\n    else -> \"F\"\n}",
            output = "score $score -> grade $grade",
        )

        var rangeSum = 0
        for (i in 1..5) {
            rangeSum += i
        }
        concepts += Concept(
            chapter = 1,
            title = "for loop",
            code = "var sum = 0\nfor (i in 1..5) sum += i",
            output = "sum 1..5 = $rangeSum",
        )

        var countdown = 5
        var factorial = 1
        while (countdown > 1) {
            factorial *= countdown
            countdown--
        }
        concepts += Concept(
            chapter = 1,
            title = "while loop",
            code = "var n = 5\nvar factorial = 1\nwhile (n > 1) {\n    factorial *= n\n    n--\n}",
            output = "5! = $factorial",
        )

        val numbers = listOf(1, 2, 3, 4, 5, 6)
        val evenSquares = numbers.filter { it % 2 == 0 }.map { it * it }
        concepts += Concept(
            chapter = 1,
            title = "filter and map",
            code = "listOf(1, 2, 3, 4, 5, 6)\n    .filter { it % 2 == 0 }\n    .map { it * it }",
            output = "even squares = $evenSquares",
        )

        val words = listOf("sat", "math", "read", "write")
        val byLength = words.groupBy { it.length }
        concepts += Concept(
            chapter = 1,
            title = "groupBy",
            code = "listOf(\"sat\", \"math\", \"read\", \"write\")\n    .groupBy { it.length }",
            output = "by length = $byLength",
        )

        val product = listOf(1, 2, 3, 4).fold(1) { accumulator, value -> accumulator * value }
        concepts += Concept(
            chapter = 1,
            title = "fold",
            code = "listOf(1, 2, 3, 4)\n    .fold(1) { acc, value -> acc * value }",
            output = "product = $product",
        )

        val ranked = listOf(1200, 1550, 1340).sortedByDescending { it }
        concepts += Concept(
            chapter = 1,
            title = "sortedByDescending",
            code = "listOf(1200, 1550, 1340)\n    .sortedByDescending { it }",
            output = "ranked = $ranked",
        )

        val app = "RonanSAT"
        val version = 3
        val label = "$app v$version has ${app.length} letters"
        concepts += Concept(
            chapter = 1,
            title = "String templates",
            code = "val app = \"RonanSAT\"\nval version = 3\n\"\$app v\$version has \${app.length} letters\"",
            output = label,
        )

        val odds = (1..10 step 2).toList()
        concepts += Concept(
            chapter = 1,
            title = "Ranges and progressions",
            code = "(1..10 step 2).toList()",
            output = "odds = $odds",
        )

        val defaultGreeting = greet()
        val namedGreeting = greet(name = "Ada", greeting = "Hi")
        concepts += Concept(
            chapter = 2,
            title = "Default and named arguments",
            code = "fun greet(name: String = \"student\", greeting: String = \"Hello\")\ngreet()\ngreet(name = \"Ada\", greeting = \"Hi\")",
            output = "$defaultGreeting / $namedGreeting",
        )

        val shouted = "ronan".shout()
        concepts += Concept(
            chapter = 2,
            title = "Extension function",
            code = "fun String.shout() = uppercase() + \"!\"\n\"ronan\".shout()",
            output = "shouted = $shouted",
        )

        val doubledTwice = applyTwice(3) { it * 2 }
        concepts += Concept(
            chapter = 2,
            title = "Higher-order function and lambda",
            code = "fun applyTwice(value: Int, operation: (Int) -> Int)\napplyTwice(3) { it * 2 }",
            output = "doubled twice = $doubledTwice",
        )

        val traced = trace("answer") { 6 * 7 }
        concepts += Concept(
            chapter = 2,
            title = "Inline function",
            code = "inline fun <T> trace(label: String, block: () -> T) = block()\ntrace(\"answer\") { 6 * 7 }",
            output = "traced value = $traced",
        )

        val varargSum = sumAll(2, 4, 6)
        concepts += Concept(
            chapter = 2,
            title = "vararg parameters",
            code = "fun sumAll(vararg numbers: Int) = numbers.sum()\nsumAll(2, 4, 6)",
            output = "vararg sum = $varargSum",
        )

        val user = DemoUser(name = "Ada", age = 20)
        val (userName, userAge) = user
        val older = user.copy(age = userAge + 1)
        concepts += Concept(
            chapter = 3,
            title = "Data class copy and destructuring",
            code = "val user = DemoUser(\"Ada\", 20)\nval (name, age) = user\nuser.copy(age = age + 1)",
            output = "$userName is $userAge, copy age ${older.age}",
        )

        val hard = DemoLevel.HARD
        val weights = DemoLevel.entries.joinToString { "${it.name}=${it.weight}" }
        concepts += Concept(
            chapter = 3,
            title = "Enum with properties",
            code = "enum class DemoLevel(val weight: Double) { EASY(1.0), HARD(1.6) }\nDemoLevel.entries",
            output = "selected ${hard.name}, weights $weights",
        )

        val shape: DemoShape = DemoShape.Rectangle(width = 3.0, height = 4.0)
        val shapeArea = shape.area()
        concepts += Concept(
            chapter = 3,
            title = "Sealed class and exhaustive when",
            code = "sealed class DemoShape\nfun DemoShape.area() = when (this) {\n    is Circle -> ...\n    is Rectangle -> width * height\n}",
            output = "rectangle area = $shapeArea",
        )

        DemoCounter.value = 0
        DemoCounter.increment()
        DemoCounter.increment()
        val counterValue = DemoCounter.value
        concepts += Concept(
            chapter = 3,
            title = "Object singleton",
            code = "object DemoCounter { var value = 0; fun increment() = ++value }\nDemoCounter.increment()",
            output = "counter value = $counterValue",
        )

        val session = DemoSession.create(seed = 7)
        concepts += Concept(
            chapter = 3,
            title = "Companion object factory",
            code = "class DemoSession private constructor(val token: String) {\n    companion object { fun create(seed: Int) = DemoSession(\"token-\$seed\") }\n}",
            output = "token = ${session.token}",
        )

        val student = DemoStudent(name = "Ada")
        val studentGreeting = student.greet()
        concepts += Concept(
            chapter = 3,
            title = "Interface, abstract class and override",
            code = "interface DemoGreeter { fun greet(): String }\nabstract class DemoPerson(val name: String) : DemoGreeter\nclass DemoStudent(name: String) : DemoPerson(name)",
            output = studentGreeting,
        )

        val dog = DemoDog()
        val dogSpeech = dog.speak()
        concepts += Concept(
            chapter = 3,
            title = "Open class and override",
            code = "open class DemoAnimal(val sound: String) { open fun speak() = sound }\nclass DemoDog : DemoAnimal(\"Woof\") { override fun speak() = \"\$sound!\" }",
            output = "dog says $dogSpeech",
        )

        val bigger = largerOf(3, 9)
        concepts += Concept(
            chapter = 3,
            title = "Generics with an upper bound",
            code = "fun <T : Comparable<T>> largerOf(a: T, b: T): T = if (a >= b) a else b\nlargerOf(3, 9)",
            output = "larger = $bigger",
        )

        val config = DemoConfig()
        config.endpoint = "https://ronansat.app"
        val endpoint = config.endpoint
        concepts += Concept(
            chapter = 3,
            title = "lateinit",
            code = "class DemoConfig { lateinit var endpoint: String }\nconfig.endpoint = \"https://ronansat.app\"",
            output = "endpoint = $endpoint",
        )

        val lazyBanner: String by lazy { "Ronan" + "SAT" }
        val banner = lazyBanner
        concepts += Concept(
            chapter = 3,
            title = "by lazy",
            code = "val banner: String by lazy { \"Ronan\" + \"SAT\" }",
            output = "banner = $banner",
        )

        val runLength = StringBuilder().apply { append("Ronan") }
            .also { it.append("SAT") }
            .run { toString().length }
        val withLength = with(StringBuilder("SAT")) { length }
        concepts += Concept(
            chapter = 3,
            title = "Scope functions",
            code = "StringBuilder().apply { append(\"Ronan\") }\n    .also { it.append(\"SAT\") }\n    .run { toString().length }\nwith(StringBuilder(\"SAT\")) { length }",
            output = "run = $runLength, with = $withLength",
        )

        return concepts
    }
}

private enum class DemoLevel(val weight: Double) {
    EASY(1.0),
    HARD(1.6),
}

private sealed class DemoShape {
    data class Circle(val radius: Double) : DemoShape()
    data class Rectangle(val width: Double, val height: Double) : DemoShape()
}

private fun DemoShape.area(): Double = when (this) {
    is DemoShape.Circle -> 3.14 * radius * radius
    is DemoShape.Rectangle -> width * height
}

private interface DemoGreeter {
    fun greet(): String
}

private abstract class DemoPerson(val name: String) : DemoGreeter {
    abstract fun role(): String
    override fun greet(): String = "Hello, $name (${role()})"
}

private class DemoStudent(name: String) : DemoPerson(name) {
    override fun role(): String = "student"
}

private open class DemoAnimal(val sound: String) {
    open fun speak(): String = sound
}

private class DemoDog : DemoAnimal("Woof") {
    override fun speak(): String = "$sound!"
}

private object DemoCounter {
    var value: Int = 0
    fun increment(): Int = ++value
}

private class DemoConfig {
    lateinit var endpoint: String
}

private data class DemoUser(val name: String, val age: Int)

private class DemoSession private constructor(val token: String) {
    companion object {
        fun create(seed: Int): DemoSession = DemoSession("token-$seed")
    }
}

private fun <T : Comparable<T>> largerOf(first: T, second: T): T = if (first >= second) first else second

private fun greet(name: String = "student", greeting: String = "Hello"): String = "$greeting, $name"

private fun String.shout(): String = uppercase() + "!"

private fun applyTwice(value: Int, operation: (Int) -> Int): Int = operation(operation(value))

private inline fun <T> trace(label: String, block: () -> T): T = block()

private fun sumAll(vararg numbers: Int): Int = numbers.sum()
