
import unittest
from unittest.mock import patch

import main


class HAQAITests(unittest.TestCase):

    def setUp(self):
        self.client = main.app.test_client()

    def test_home(self):
        response = self.client.get("/")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["status"], "HAQ AI server running")

    def test_health(self):
        response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)

    @patch("main.ask_ai", return_value="HAQ AI test answer")
    def test_chat(self, mock_ai):
        response = self.client.post(
            "/ask",
            json={
                "question": "Hello",
                "language": "English"
            }
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["answer"], "HAQ AI test answer")

    @patch("main.ask_ai", return_value="Test complaint")
    def test_complaint(self, mock_ai):
        response = self.client.post(
            "/complaint",
            json={
                "company": "ABC Store",
                "problem": "Damaged product",
                "language": "English"
            }
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json["complaint"], "Test complaint")

    def test_empty_question(self):
        response = self.client.post("/ask", json={"question": ""})
        self.assertEqual(response.status_code, 400)

    def test_empty_complaint(self):
        response = self.client.post(
            "/complaint",
            json={"problem": ""}
        )
        self.assertEqual(response.status_code, 400)


if __name__ == "__main__":
    unittest.main()
