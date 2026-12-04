def choose_task(task):
    """Normalize supported file-analysis tasks."""
    allowed = {"analyze", "scan", "ask", "summarize"}
    task = (task or "analyze").strip().lower()
    return task if task in allowed else "analyze"
