ALLOWED_MIME_TYPES = {
    "image/jpeg", "image/png", "image/webp", "application/pdf"
}
MAX_FILE_BYTES = 10 * 1024 * 1024

def build_file_instruction(task, question):
    if task == "scan":
        return (
            "Read the uploaded bill, invoice, receipt or document. Extract "
            "company, date, bill number, customer details, items, quantities, "
            "prices, subtotal, tax, discount and total. If missing or unreadable, "
            "write 'Not visible'. Never guess."
        )
    if task == "ask":
        return (
            "Answer the user's question using the uploaded file as context. "
            "If the answer is not present, say so. Do not invent information. "
            "User question: " + question
        )
    if task == "summarize":
        return (
            "Summarize the uploaded file, including important points, dates, "
            "amounts, names and actions required. Do not invent missing details."
        )
    return (
        "Inspect the uploaded image or PDF. Explain what it contains and identify "
        "important details. Do not guess unclear information."
    )
