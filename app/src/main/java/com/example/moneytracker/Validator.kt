object Validator {
    fun isValidAmount(amount: Double?) = amount != null && amount > 0
    fun isValidCategory(category: String?) = !category.isNullOrBlank()
}