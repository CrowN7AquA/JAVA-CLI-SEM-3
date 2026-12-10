# NOWLINE test checklist

Local automated tests (executed): see TEST_RESULTS.txt. Java compilation used `javac --release 17` with locally available Gson classes. Maven resolution and live integration were not available in the packaging environment.

## Run on your MySQL installation before submission

| Test | Action | Expected result | Status |
|---|---|---|---|
| DB-01 | Run fresh schema and launch | Connected; main menu | Not run here |
| DB-02 | Register valid user; restart; log in | Account persists | Not run here |
| DB-03 | Duplicate email, invalid email, mismatched passwords | Clear rejection | Not run here |
| DB-04 | Log in with incorrect DB or account password | Clear failure, no crash | Not run here |
| DB-05 | Enter invalid menu choice and then 0 | Reprompt or return | Not run here |
| NEWS-01 | Fetch latest news with valid key | Real titles and dates | Not run here |
| NEWS-02 | Remove key / disconnect and browse | Clearly labelled cache or no results | Not run here |
| NEWS-03 | Set two interests and browse personalized news | Parallel retrieval, unique URLs | Not run here |
| NEWS-04 | Bookmark/favourite twice; remove once | No duplicate; remove only own row | Not run here |
| QUIZ-01 | Take General Knowledge quiz online | Real API MCQs, score, attempt ID | Not run here |
| QUIZ-02 | Take news-reading quiz online | Article-summary questions, source links | Not run here |
| QUIZ-03 | Invalid answer, skip, cancel | Retry; skip scores zero; cancellation not saved | Not run here |
| QUIZ-04 | Complete quiz then restart | History and answer text persist | Not run here |
| ADMIN-01 | Log in with admin credentials, choose user | User preferences and attempts visible | Not run here |
| ADMIN-02 | Disable user's quiz; log in as user | Quiz blocked, news available; old attempts remain | Not run here |
| ADMIN-03 | Re-enable quiz; deactivate/reactivate account | Access restored / login blocked then restored | Not run here |
| TX-01 | Set two preferences then replace them | Only latest choices present | Not run here |
| TX-02 | In a disposable DB, force quiz answer INSERT to fail | Entire attempt rolls back, no orphan attempt | Not run here |
| FILE-01 | Export user quiz history and admin cached news | CSV opens with correct headers and rows | Not run here |
| MIG-01 | On backup copy of previous schema run upgrade | Original accounts and attempts preserved; answer counts match | Not run here |

Do not mark unexecuted tests as passed. For evaluation save screenshots of the actual CLI, MySQL records and exports after performing these checks. Use disposable databases for failure tests.


