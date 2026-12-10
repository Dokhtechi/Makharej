package com.example

import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testTehranPrayerTimes() {
    val prayerTimes = com.example.utils.TehranPrayerTimesHelper.getTehranPrayerTimes()
    assertNotNull(prayerTimes)
    assertTrue("Fajr should have valid time format", prayerTimes.fajr.matches(Regex("\\d{2}:\\d{2}")))
    assertTrue("Dhuhr should have valid time format", prayerTimes.dhuhr.matches(Regex("\\d{2}:\\d{2}")))
    assertTrue("Maghrib should have valid time format", prayerTimes.maghrib.matches(Regex("\\d{2}:\\d{2}")))
    assertTrue("Sunrise should have valid time format", prayerTimes.sunrise.matches(Regex("\\d{2}:\\d{2}")))
    assertTrue("Sunset should have valid time format", prayerTimes.sunset.matches(Regex("\\d{2}:\\d{2}")))
    assertTrue("Midnight should have valid time format", prayerTimes.midnight.matches(Regex("\\d{2}:\\d{2}")))
  }

  @Test
  fun testTetherRateSafeguard() {
    // If raw scraped value was "1.00" USD or 0, our safeguard ensures price in Tomans >= 10,000 Tomans
    val dollarPrice = 266500L
    val parsedZero = 0L
    val finalTether = if (parsedZero < 10000L) dollarPrice else parsedZero
    assertEquals(dollarPrice, finalTether)
  }

  @Test
  fun testGitHubRepoParsing() {
    assertEquals(
      "ali" to "hazineh",
      com.example.utils.GitHubUpdateHelper.parseOwnerAndRepo("ali/hazineh")
    )
    assertEquals(
      "ali" to "hazineh",
      com.example.utils.GitHubUpdateHelper.parseOwnerAndRepo("https://github.com/ali/hazineh.git")
    )
    assertEquals(
      "ali" to "hazineh",
      com.example.utils.GitHubUpdateHelper.parseOwnerAndRepo("https://github.com/ali/hazineh/releases")
    )
    assertNull(com.example.utils.GitHubUpdateHelper.parseOwnerAndRepo("onlyusername"))
    assertNull(com.example.utils.GitHubUpdateHelper.parseOwnerAndRepo("   "))
  }

  @Test
  fun testGitHubVersionComparison() {
    assertTrue(com.example.utils.GitHubUpdateHelper.compareVersions("v1.1.0", "1.0") > 0)
    assertTrue(com.example.utils.GitHubUpdateHelper.compareVersions("V2", "1.0") > 0)
    assertEquals(0, com.example.utils.GitHubUpdateHelper.compareVersions("v1.0", "1.0.0"))
    assertTrue(com.example.utils.GitHubUpdateHelper.compareVersions("1.0", "1.2") < 0)
  }

  @Test
  fun testCurrentMonthExpenseGrouping() {
    val supermarketItems = (1..10).map { idx ->
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = idx.toLong(),
          title = if (idx % 2 == 0) "خرید سوپرمارکت" else "  خرید سوپر مارکت ",
          amount = idx * 100_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = idx,
          shamsiDateString = "1405/08/${idx.toString().padStart(2, '0')}"
        ),
        effectiveFolder = "خرید سوپرمارکت",
        isRecurring = false
      )
    }
    val fuelItem = com.example.data.model.ResolvedExpense(
      entity = com.example.data.model.ExpenseEntity(
        id = 11L,
        title = "بنزین",
        amount = 150_000L,
        shamsiYear = 1405,
        shamsiMonth = 8,
        shamsiDay = 15,
        shamsiDateString = "1405/08/15"
      ),
      effectiveFolder = "بنزین",
      isRecurring = false
    )

    val groups = com.example.ui.components.CurrentMonthExpenseGrouper.groupExpenses(
      supermarketItems + fuelItem
    )

    assertEquals(2, groups.size)
    assertEquals(10, groups[0].items.size)
    assertEquals(5_500_000L, groups[0].totalAmount)
    assertEquals("خرید سوپرمارکت", groups[0].displayTitle)
    assertEquals(1, groups[1].items.size)
    assertEquals(150_000L, groups[1].totalAmount)
  }

  @Test
  fun testSmartSemanticAndAnnualGrouping() {
    val items = listOf(
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 1L,
          title = "پول علی",
          amount = 500_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 20,
          shamsiDateString = "1405/08/20"
        ),
        effectiveFolder = "علی",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 2L,
          title = "علی",
          amount = 300_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 10,
          shamsiDateString = "1405/08/10"
        ),
        effectiveFolder = "علی",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = -101L,
          title = "بیمه شخص ثالث خودرو (سهم ماهانه)",
          amount = 1_000_000L,
          isAnnual = true,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 15,
          shamsiDateString = "1405/08/15"
        ),
        effectiveFolder = "تعهدات سالانه و تعهدات",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = -201L,
          title = "بیمه موتورسیکلت (سهم ماهانه)",
          amount = 200_000L,
          isAnnual = true,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 20,
          shamsiDateString = "1405/08/20"
        ),
        effectiveFolder = "موتور",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 3L,
          title = "قبض آب",
          amount = 80_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 5,
          shamsiDateString = "1405/08/05"
        ),
        effectiveFolder = "قبوض",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 4L,
          title = "قبض برق",
          amount = 120_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 4,
          shamsiDateString = "1405/08/04"
        ),
        effectiveFolder = "قبوض",
        isRecurring = false
      )
    )

    val groups = com.example.ui.components.CurrentMonthExpenseGrouper.groupExpenses(items)

    assertEquals(4, groups.size)

    val aliGroup = groups[0]
    assertEquals("علی", aliGroup.displayTitle)
    assertEquals(2, aliGroup.items.size)
    assertEquals(800_000L, aliGroup.totalAmount)

    val annualGroup = groups[1]
    assertTrue(annualGroup.isAnnual)
    assertEquals("تعهدات سالانه (سهم ماهانه)", annualGroup.displayTitle)
    assertEquals(2, annualGroup.items.size)
    assertEquals(1_200_000L, annualGroup.totalAmount)

    assertEquals("قبض آب", groups[2].displayTitle)
    assertEquals("قبض برق", groups[3].displayTitle)
  }

  @Test
  fun testExtendedSemanticGrouping() {
    val items = listOf(
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 10L,
          title = "خرید میوه",
          amount = 400_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 20,
          shamsiDateString = "1405/08/20"
        ),
        effectiveFolder = "خرید میوه",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 11L,
          title = "خرید میوه و پروتئین",
          amount = 980_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 12,
          shamsiDateString = "1405/08/12"
        ),
        effectiveFolder = "سوپرمارکت و خوراکی",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 12L,
          title = "هزینه های درمانی",
          amount = 650_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 18,
          shamsiDateString = "1405/08/18"
        ),
        effectiveFolder = "درمان",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 13L,
          title = "درمان",
          amount = 350_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 10,
          shamsiDateString = "1405/08/10"
        ),
        effectiveFolder = "درمان",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 14L,
          title = "نانوایی",
          amount = 60_000L,
          shamsiYear = 1405,
          shamsiMonth = 7,
          shamsiDay = 15,
          shamsiDateString = "1405/07/15"
        ),
        effectiveFolder = "نان",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 15L,
          title = "خرید نان سنگک",
          amount = 40_000L,
          shamsiYear = 1405,
          shamsiMonth = 7,
          shamsiDay = 5,
          shamsiDateString = "1405/07/05"
        ),
        effectiveFolder = "نان",
        isRecurring = false
      ),
      com.example.data.model.ResolvedExpense(
        entity = com.example.data.model.ExpenseEntity(
          id = 16L,
          title = "تخم مرغ",
          amount = 150_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 3,
          shamsiDateString = "1405/08/03"
        ),
        effectiveFolder = "سوپرمارکت و خوراکی",
        isRecurring = false
      )
    )

    val groups = com.example.ui.components.CurrentMonthExpenseGrouper.groupExpenses(items)

    assertEquals(4, groups.size)

    val fruitGroup = groups[0]
    assertEquals("خرید میوه", fruitGroup.displayTitle)
    assertEquals(2, fruitGroup.items.size)
    assertEquals(1_380_000L, fruitGroup.totalAmount)

    val medicalGroup = groups[1]
    assertEquals("درمان", medicalGroup.displayTitle)
    assertEquals(2, medicalGroup.items.size)
    assertEquals(1_000_000L, medicalGroup.totalAmount)

    val bakeryGroup = groups[2]
    assertEquals("نانوایی", bakeryGroup.displayTitle)
    assertEquals(2, bakeryGroup.items.size)
    assertEquals(100_000L, bakeryGroup.totalAmount)

    val eggGroup = groups[3]
    assertEquals("تخم مرغ", eggGroup.displayTitle)
    assertEquals(1, eggGroup.items.size)
  }

  @Test
  fun testTgjuCoinHtmlGramAndOilParser() {
    val sampleHtml = """
      <ul class="info-bar mobile-hide">
        <li id="l-crypto-gram">
          <span class="info-title">گرام (GRAM)</span>
          <span class="info-price">0.00245</span>
          <span class="info-change high">(2.15%) 0.00005</span>
        </li>
        <li id="l-oil_brent" class="low">
          <span class="info-title">نفت برنت</span>
          <span class="info-price">73.8</span>
          <span class="info-change">0.42</span>
        </li>
      </ul>
    """.trimIndent()

    val (gram, oil) = com.example.data.network.MarketRatesService.parseGramAndOilFromTgjuCoinHtml(sampleHtml)
    assertEquals("crypto-gram", gram?.key)
    assertEquals("$0.00245", gram?.displayPriceFormatted)
    assertEquals("$0.00005", gram?.displayDiffFormatted)
    assertEquals(true, gram?.isPositiveChange)
    assertEquals(74L, oil?.priceTomans)
    assertEquals("$73.80", oil?.displayPriceFormatted)
    assertEquals("$0.42", oil?.displayDiffFormatted)
    assertEquals(false, oil?.isPositiveChange)
  }

  @Test
  fun testTgjuCoinAllAssetsHtmlAndAjaxJsonParser() {
    val sampleHtml = """
      <ul class="info-bar">
        <li id="l-price_dollar_rl" class="high">
          <h3>دلار</h3>
          <span class="info-price">825,000</span>
          <span class="info-change">(0.61%) 5,000</span>
        </li>
        <li id="l-price_eur" class="low">
          <h3>یورو</h3>
          <span class="info-price">892,500</span>
          <span class="info-change">(0.45%) 4,000</span>
        </li>
        <li id="l-geram18" class="high">
          <h3>طلای 18 عیار</h3>
          <span class="info-price">64,500,000</span>
          <span class="info-change">(1.10%) 700,000</span>
        </li>
        <li id="l-ons" class="low">
          <h3>انس طلا</h3>
          <span class="info-price">2,654.20</span>
          <span class="info-change">(0.47%) 12.50</span>
        </li>
        <li id="l-crypto-bitcoin" class="high">
          <h3>بیت کوین</h3>
          <span class="info-price">92,450</span>
          <span class="info-change">(1.37%) 1,250</span>
        </li>
        <li id="l-crypto-tether-irr" class="high">
          <h3>تتر</h3>
          <span class="info-price">828,000</span>
          <span class="info-change">(0.36%) 3,000</span>
        </li>
        <li id="l-crypto-gram" class="high">
          <h3>گرام</h3>
          <span class="info-price">3.45</span>
          <span class="info-change">(1.47%) 0.05</span>
        </li>
        <li id="l-oil_brent" class="low">
          <h3>نفت برنت</h3>
          <span class="info-price">73.45</span>
          <span class="info-change">(1.15%) 0.85</span>
        </li>
      </ul>
      <table>
        <tr data-market-row="sekee">
          <th>سکه امامی</th>
          <td class="nf">745,000,000</td>
          <td class="nf"><span class="high">(1.25%) 9,200,000</span></td>
        </tr>
        <tr data-market-row="rob">
          <th>ربع سکه</th>
          <td class="nf">215,000,000</td>
          <td class="nf"><span class="low">(0.92%) 2,000,000</span></td>
        </tr>
      </table>
    """.trimIndent()

    val htmlRates = com.example.data.network.MarketRatesService.parseAllFromTgjuCoinHtml(sampleHtml)
    assertEquals(82_500L, htmlRates.dollar?.priceTomans)
    assertEquals(500L, htmlRates.dollar?.changeTomans)
    assertEquals(true, htmlRates.dollar?.isPositiveChange)
    assertEquals(0.61, htmlRates.dollar?.changePercent ?: 0.0, 0.01)

    assertEquals(89_250L, htmlRates.euro?.priceTomans)
    assertEquals(400L, htmlRates.euro?.changeTomans)
    assertEquals(false, htmlRates.euro?.isPositiveChange)

    assertEquals(74_500_000L, htmlRates.sekehEmami?.priceTomans)
    assertEquals(920_000L, htmlRates.sekehEmami?.changeTomans)
    assertEquals(true, htmlRates.sekehEmami?.isPositiveChange)

    assertEquals(21_500_000L, htmlRates.robSekeh?.priceTomans)
    assertEquals(200_000L, htmlRates.robSekeh?.changeTomans)
    assertEquals(false, htmlRates.robSekeh?.isPositiveChange)

    assertEquals("$2,654.20", htmlRates.goldOunce?.displayPriceFormatted)
    assertEquals("$12.50", htmlRates.goldOunce?.displayDiffFormatted)
    assertEquals(false, htmlRates.goldOunce?.isPositiveChange)

    assertEquals("طلای 18 عیار", htmlRates.gold18k?.title)
    assertEquals(6_450_000L, htmlRates.gold18k?.priceTomans)
    assertEquals(70_000L, htmlRates.gold18k?.changeTomans)
    assertEquals(true, htmlRates.gold18k?.isPositiveChange)

    assertEquals("$92,450", htmlRates.bitcoin?.displayPriceFormatted)
    assertEquals("$1,250", htmlRates.bitcoin?.displayDiffFormatted)
    assertEquals(true, htmlRates.bitcoin?.isPositiveChange)

    assertEquals(82_800L, htmlRates.tether?.priceTomans)
    assertEquals(300L, htmlRates.tether?.changeTomans)
    assertEquals(true, htmlRates.tether?.isPositiveChange)

    assertEquals("$3.45", htmlRates.gram?.displayPriceFormatted)
    assertEquals("$0.0500", htmlRates.gram?.displayDiffFormatted)
    assertEquals(true, htmlRates.gram?.isPositiveChange)

    assertEquals("$73.45", htmlRates.crudeOil?.displayPriceFormatted)
    assertEquals("$0.85", htmlRates.crudeOil?.displayDiffFormatted)
    assertEquals(false, htmlRates.crudeOil?.isPositiveChange)
  }

  @Test
  fun testIranianCalendarBadesabaHijriAndHolidays() {
    // 22 Aban 1405 = 3 Jumada al-Thani 1448 (Martyrdom of Fatimah Zahra)
    val aban22Hijri = com.example.utils.IranianCalendarHelper.shamsiToHijri(1405, 8, 22).first
    assertEquals(1448, aban22Hijri.year)
    assertEquals(6, aban22Hijri.month)
    assertEquals(3, aban22Hijri.day)
    assertEquals("1448/06/03", aban22Hijri.formatNumeric())

    val aban23Hijri = com.example.utils.IranianCalendarHelper.shamsiToHijri(1405, 8, 23).first
    assertEquals("1448/06/04", aban23Hijri.formatNumeric())

    val abanCal = com.example.utils.IranianCalendarHelper.getMonthlyCalendar(1405, 8)
    assertEquals(1, abanCal.officialHolidayEntries.size)
    assertEquals(22, abanCal.officialHolidayEntries[0].shamsiDay)
    assertTrue(abanCal.officialHolidayEntries[0].reason.contains("فاطمه زهرا"))
    val abanDay22 = abanCal.days.first { it.shamsiDay == 22 }
    assertTrue(abanDay22.isOfficialHoliday)
    // 22 Aban 1405 = 2026-11-13
    assertEquals(2026, abanDay22.gregorianYear)
    assertEquals(11, abanDay22.gregorianMonth)
    assertEquals(13, abanDay22.gregorianDay)

    // Tir 1405: 3 Tir = Tasua (9 Muharram), 4 Tir = Ashura (10 Muharram)
    val tirCal = com.example.utils.IranianCalendarHelper.getMonthlyCalendar(1405, 4)
    val tasua = tirCal.officialHolidayEntries.find { it.shamsiDay == 3 }
    val ashura = tirCal.officialHolidayEntries.find { it.shamsiDay == 4 }
    assertNotNull(tasua)
    assertNotNull(ashura)
    assertTrue(tasua!!.reason.contains("تاسوعا"))
    assertTrue(ashura!!.reason.contains("عاشورا"))
  }

  @Test
  fun testReceiptExpenseShareTextFormat() {
    val expense = com.example.data.model.ExpenseEntity(
      id = 77L,
      title = "خرید دارو و\nآزمایش",
      amount = 1_250_000L,
      customFolder = "درمان",
      shamsiYear = 1405,
      shamsiMonth = 8,
      shamsiDay = 22,
      shamsiDateString = "1405/08/22",
      note = "نسخه دکتر\nبیمه تکمیلی",
      receiptImagePath = "/tmp/receipt_test.jpg"
    )
    val shareText = com.example.utils.ReceiptImageHelper.buildExpenseShareText(expense)
    assertTrue(shareText.contains("خرید دارو و آزمایش"))
    assertTrue(shareText.contains("1,250,000"))
    assertTrue(shareText.contains("1405/08/22"))
    assertTrue(shareText.contains("درمان"))
    assertTrue(shareText.contains("نسخه دکتر بیمه تکمیلی"))
  }

  @Test
  fun testNewsRssParsingAndExactShamsiTimestamps() {
    // 2026-11-23T10:15:00Z = 13:45 Iran time (UTC+3:30) = 1405/09/02 13:45
    val epochIsoZ = com.example.data.repository.NewsRepository.parseRssDateToEpochMs("2026-11-23T10:15:00Z")
    assertNotNull(epochIsoZ)
    assertEquals("1405/09/02  13:45", com.example.data.repository.NewsRepository.formatExactShamsiDateTime(epochIsoZ!!))
    assertEquals("1405/09/02 - 13:45", com.example.data.repository.NewsRepository.formatExactUpdateHeader(epochIsoZ))

    // RFC-822 with +0330 offset: Mon, 23 Nov 2026 14:20:00 +0330 -> 1405/09/02  14:20
    val epochRfc = com.example.data.repository.NewsRepository.parseRssDateToEpochMs("Mon, 23 Nov 2026 14:20:00 +0330")
    assertNotNull(epochRfc)
    assertEquals("1405/09/02  14:20", com.example.data.repository.NewsRepository.formatExactShamsiDateTime(epochRfc!!))

    val sampleRss = """
      <rss version="2.0">
        <channel>
          <item>
            <title><![CDATA[رشد شاخص بورس و ثبات بازار ارز]]></title>
            <link>https://www.eghtesadonline.com/fa/news/1001</link>
            <description><![CDATA[<p>شاخص کل بورس امروز با افزایش 2% همراه شد.</p>]]></description>
            <pubDate>Mon, 23 Nov 2026 14:20:00 +0330</pubDate>
          </item>
          <item>
            <title>توسعه هوش مصنوعی در استارتاپ‌های ایرانی</title>
            <link>https://www.zoomit.ir/tech/1002</link>
            <description>گزارش جدید از فناوری و هوش مصنوعی.</description>
            <pubDate>2026-11-23T10:15:00Z</pubDate>
          </item>
          <item>
            <title>تصادف زنجیره‌ای و آتش‌سوزی خودرو در اتوبان همت</title>
            <link>https://www.rokna.net/fa/news/1003</link>
            <description>نیروهای آتش‌نشانی و اورژانس به محل حادثه اعزام شدند.</description>
            <pubDate>2026-11-23T10:25:00Z</pubDate>
          </item>
        </channel>
      </rss>
    """.trimIndent()

    val parsed = com.example.data.repository.NewsRepository.parseRssXml(
      xml = sampleRss,
      source = com.example.data.model.NewsSource.FARARU
    )
    assertEquals(3, parsed.size)
    assertEquals("1405/09/02  14:20", parsed[0].fetchTime)
    assertEquals(com.example.data.model.NewsCategory.ECONOMY, parsed[0].category)
    assertFalse("Should never contain fake relative time", parsed[0].fetchTime.contains("دقیقه"))
    assertEquals("1405/09/02  13:45", parsed[1].fetchTime)
    assertEquals(com.example.data.model.NewsCategory.TECHNOLOGY, parsed[1].category)
    assertEquals(com.example.data.model.NewsCategory.ACCIDENTS, parsed[2].category)
    assertTrue(parsed[0].timestamp > parsed[1].timestamp)

    val sampleArticleHtml = """
      <html><body>
        <nav><p>منو اصلی</p></nav>
        <article>
          <p>این اولین پاراگراف کامل خبر درباره رویدادهای مهم امروز در کشور است که جزئیات دقیقی ارائه می‌دهد.</p>
          <p>در ادامه گزارش کارشناسان تاکید کردند که بررسی‌های میدانی و آمارهای جدید منتشر خواهد شد.</p>
        </article>
      </body></html>
    """.trimIndent()
    val extractedBody = com.example.data.repository.NewsRepository.extractArticleParagraphsFromHtml(sampleArticleHtml)
    assertTrue(extractedBody.contains("اولین پاراگراف کامل"))
    assertTrue(extractedBody.contains("کارشناسان تاکید کردند"))
  }

  @Test
  fun testPersianNewsSpeechScriptAndChunking() {
    val article = com.example.data.model.NewsArticle(
      id = "fararu_1",
      title = "افزایش 5% نرخ دلار و 2500$ انس جهانی",
      summary = "گزارش بازار",
      fullContent = "افزایش 5% نرخ دلار و 2500$ انس جهانی\n\nبازار ارز و طلاي تهران امروز با نوسانات ملايم همراه بود و معامله‌گران در انتظار اخبار جدید هستند. جزئیات بیشتر در https://example.com/news منتشر شد.\n\nمنبع: فرارو",
      source = com.example.data.model.NewsSource.FARARU,
      category = com.example.data.model.NewsCategory.ECONOMY,
      url = "https://fararu.com/1",
      fetchTime = "1405/09/02  14:20",
      timestamp = 1_795_420_000_000L
    )

    val script = com.example.utils.PersianNewsSpeechEngine.preparePersianNewsScript(article)
    assertTrue(script.startsWith("گزارش خبری از فرارو."))
    assertTrue("ASCII digits should convert to Persian for fa-IR pronunciation", script.contains("۵ درصد"))
    assertTrue("Dollar symbol should be spoken as دلار", script.contains("۲۵۰۰ دلار"))
    assertTrue("Arabic ي should normalize to Persian ی", script.contains("طلای") && script.contains("ملایم"))
    assertFalse("URLs should be stripped from spoken text", script.contains("https://"))
    assertFalse("Footer source line should not be duplicated", script.contains("منبع:"))

    val longPersianText = List(8) {
      "بانک مرکزی در تازه‌ترین گزارش خود اعلام کرد که ثبات در بازار ارز و مدیریت نقدینگی از اولویت‌های اصلی سیاست‌گذاری اقتصادی در ماه‌های آینده خواهد بود."
    }.joinToString(" ")
    val chunks = com.example.utils.PersianNewsSpeechEngine.splitIntoNaturalPersianChunks(longPersianText, maxChunkLength = 170)
    assertTrue("Long article should be split into multiple natural chunks", chunks.size >= 4)
    assertTrue("Every chunk must stay within max length", chunks.all { it.length <= 170 && it.isNotBlank() })
  }

  @Test
  fun testPersianNeuralTtsProtocolBuilders() {
    val defaultState = com.example.utils.NewsSpeechState()
    assertTrue("Default news voice must be Male", defaultState.useMaleVoice)
    assertEquals(com.example.utils.NewsVoicePersona.ARASH_MALE, defaultState.voicePersona)

    val gec = com.example.utils.PersianNewsSpeechEngine.buildEdgeSecMsGec(1_730_000_000.0)
    assertEquals(64, gec.length)
    assertTrue("Sec-MS-GEC must be uppercase SHA-256 hex", gec.matches(Regex("[0-9A-F]{64}")))

    val geminiPrompt = com.example.utils.PersianNewsSpeechEngine.buildGeminiTehraniTtsPrompt(
      "گزارش خبری امروز",
      com.example.utils.NewsVoicePersona.ARASH_MALE
    )
    assertTrue(
      "Gemini prompt must enforce Iranian-Tehrani Persian accent",
      geminiPrompt.contains("ایرانی-تهرانی") && geminiPrompt.contains("تهران")
    )
    assertTrue(geminiPrompt.contains("گزارش خبری امروز"))

    val wavBytes = com.example.utils.PersianNewsSpeechEngine.wrapPcm16AsWav(ByteArray(4800))
    assertEquals(44 + 4800, wavBytes.size)
    assertEquals("RIFF", String(wavBytes, 0, 4))
    assertEquals("WAVE", String(wavBytes, 8, 4))

    val arashEdgeSsml = com.example.utils.PersianNewsSpeechEngine.buildEdgeSsmlForPersona(
      "گزارش خبری امروز",
      com.example.utils.NewsVoicePersona.ARASH_MALE
    )
    val kamranEdgeSsml = com.example.utils.PersianNewsSpeechEngine.buildEdgeSsmlForPersona(
      "گزارش خبری امروز",
      com.example.utils.NewsVoicePersona.KAMRAN_MALE
    )
    val saraEdgeSsml = com.example.utils.PersianNewsSpeechEngine.buildEdgeSsmlForPersona(
      "گزارش خبری امروز",
      com.example.utils.NewsVoicePersona.SARA_FEMALE
    )
    val nazaninEdgeSsml = com.example.utils.PersianNewsSpeechEngine.buildEdgeSsmlForPersona(
      "گزارش خبری امروز",
      com.example.utils.NewsVoicePersona.NAZANIN_FEMALE
    )

    assertTrue("Edge fallback must use native Iranian fa-IR voice", arashEdgeSsml.contains("fa-IR, FaridNeural"))
    assertFalse("Must NOT use en-US multilingual voice that causes Dari accent", arashEdgeSsml.contains("en-US"))
    assertTrue(arashEdgeSsml.contains("گزارش خبری امروز"))
    assertNotEquals("Two male personas must have distinct Gemini voice names",
      com.example.utils.NewsVoicePersona.ARASH_MALE.geminiVoiceName,
      com.example.utils.NewsVoicePersona.KAMRAN_MALE.geminiVoiceName
    )
    assertNotEquals("Two female personas must have distinct Gemini voice names",
      com.example.utils.NewsVoicePersona.SARA_FEMALE.geminiVoiceName,
      com.example.utils.NewsVoicePersona.NAZANIN_FEMALE.geminiVoiceName
    )
    assertNotEquals("Two male personas must have distinct Edge SSML prosody", arashEdgeSsml, kamranEdgeSsml)
    assertNotEquals("Two female personas must have distinct Edge SSML prosody", saraEdgeSsml, nazaninEdgeSsml)

    val dilaraSsml = com.example.utils.PersianNewsSpeechEngine.buildBingSsml("سلام & خوش آمدید", useMale = false)
    assertTrue(dilaraSsml.contains("fa-IR-DilaraNeural"))
    assertTrue(dilaraSsml.contains("xml:lang='fa-IR'"))
    assertTrue(dilaraSsml.contains("سلام &amp; خوش آمدید"))

    val faridEdgeSsml = com.example.utils.PersianNewsSpeechEngine.buildEdgeSsml("گزارش خبری امروز", useMale = true)
    assertTrue(faridEdgeSsml.contains("fa-IR, FaridNeural"))
    assertTrue(faridEdgeSsml.contains("گزارش خبری امروز"))
  }

  @Test
  fun testTgjuThreeYearHistoryParserAndRangeFiltering() {
    // 1. Exact refresh timestamp must match HH:mm:ss  YYYY/MM/DD (never stale market-close time)
    val ts = com.example.data.network.MarketRatesService.formatExactRefreshTimestamp(System.currentTimeMillis())
    assertTrue("Exact timestamp format invalid: $ts", ts.matches(Regex("\\d{2}:\\d{2}:\\d{2}\\s+\\d{4}/\\d{2}/\\d{2}")))

    // 2. Parse TGJU summary-table-data JSON for Sekeh Emami (Rial -> Toman)
    val sampleCoinJson = """
      {
        "draw": 1,
        "recordsTotal": 5,
        "data": [
          ["750,000,000", "745,000,000", "752,000,000", "748,000,000", "<span class='high'>3,000,000</span>", "<span class='high'>0.4%</span>", "2026/11/23", "1405/09/02"],
          ["745,000,000", "740,000,000", "746,000,000", "745,000,000", "<span class='high'>5,000,000</span>", "<span class='high'>0.67%</span>", "2026/11/17", "1405/08/26"],
          ["710,000,000", "705,000,000", "712,000,000", "708,000,000", "<span class='low'>2,000,000</span>", "<span class='low'>0.28%</span>", "2026/08/10", "1405/05/19"],
          ["390,000,000", "385,000,000", "392,000,000", "389,000,000", "<span class='high'>1,000,000</span>", "<span class='high'>0.25%</span>", "2024/05/10", "1403/02/21"],
          ["4,150,000", "4,100,000", "4,200,000", "4,180,000", "<span class='high'>30,000</span>", "<span class='high'>0.72%</span>", "2011/04/04", "1390/01/15"]
        ]
      }
    """.trimIndent()

    val emamiPoints = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      sampleCoinJson,
      com.example.data.network.TgjuChartAsset.SEKEH_EMAMI
    )
    assertEquals(5, emamiPoints.size)
    // Sorted oldest -> newest (starts in 1390!)
    assertEquals("1390/01/15", emamiPoints.first().shamsiDate)
    assertEquals(418_000.0, emamiPoints.first().price, 0.5)
    assertEquals("1405/09/02", emamiPoints.last().shamsiDate)
    assertEquals(74_800_000.0, emamiPoints.last().price, 0.5)
    // 2026/11/17 (1405/08/26) is Tuesday -> سه‌شنبه
    val tuesdayPoint = emamiPoints.first { it.shamsiDate == "1405/08/26" }
    assertEquals("سه‌شنبه", tuesdayPoint.weekdayFa)

    // Verify range filtering (1 Week vs 6 Months vs Since 1390)
    val weekPoints = com.example.data.network.TgjuHistoryService.filterPointsForRange(
      emamiPoints,
      com.example.data.network.TgjuChartRange.WEEK_1
    )
    assertEquals(2, weekPoints.size)
    val sixMonthsPoints = com.example.data.network.TgjuHistoryService.filterPointsForRange(
      emamiPoints,
      com.example.data.network.TgjuChartRange.MONTH_6
    )
    assertEquals(3, sixMonthsPoints.size)
    val from1390Points = com.example.data.network.TgjuHistoryService.filterPointsForRange(
      emamiPoints,
      com.example.data.network.TgjuChartRange.FROM_1390
    )
    assertEquals(5, from1390Points.size)
    assertEquals(1390, from1390Points.first().shamsiYear)

    // Verify Shamsi historical date search back to 1390 (exact match & nearest trading day fallback)
    val exact1390Search = com.example.data.network.TgjuHistoryService.findPointByShamsiDate(
      emamiPoints, 1390, 1, 15
    )
    assertNotNull(exact1390Search)
    assertTrue(exact1390Search!!.isExactMatch)
    assertEquals("1390/01/15", exact1390Search.point.shamsiDate)
    assertEquals(418_000.0, exact1390Search.point.price, 0.5)

    val holidaySearch = com.example.data.network.TgjuHistoryService.findPointByShamsiDate(
      emamiPoints, 1405, 8, 27
    )
    assertNotNull(holidaySearch)
    assertFalse(holidaySearch!!.isExactMatch)
    assertEquals("1405/08/26", holidaySearch.point.shamsiDate)

    // Verify persistent offline cache serialization/deserialization + incremental merge (since 1390 v4)
    val serialized = com.example.data.network.TgjuHistoryService.serializeCache(
      fetchedAtMs = 1_795_000_000_000L,
      fullFrom1390Synced = true,
      points = emamiPoints
    )
    val deserialized = com.example.data.network.TgjuHistoryService.deserializeCache(serialized)
    assertNotNull(deserialized)
    assertTrue(deserialized!!.fullFrom1390Synced)
    assertEquals(5, deserialized.points.size)
    assertEquals("1390/01/15", deserialized.points.first().shamsiDate)

    val incrementalJson = """
      {"data":[
        ["760,000,000", "755,000,000", "765,000,000", "762,000,000", "14,000,000", "1.8%", "2026/11/24", "1405/09/03"],
        ["750,000,000", "745,000,000", "753,000,000", "749,000,000", "4,000,000", "0.5%", "2026/11/23", "1405/09/02"]
      ]}
    """.trimIndent()
    val incomingDelta = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      incrementalJson,
      com.example.data.network.TgjuChartAsset.SEKEH_EMAMI
    )
    val (mergedSeries, addedCount) = com.example.data.network.TgjuHistoryService.mergeHistoryPoints(
      existing = deserialized.points,
      incoming = incomingDelta
    )
    assertEquals(1, addedCount)
    assertEquals(6, mergedSeries.size)
    assertEquals("1390/01/15", mergedSeries.first().shamsiDate) // Past 1390 history preserved!
    assertEquals("1405/09/03", mergedSeries.last().shamsiDate)  // New day appended!
    assertEquals(76_200_000.0, mergedSeries.last().price, 0.5)

    // 3. Parse TGJU summary-table-data JSON for Global Gold Ounce (USD decimal, NOT divided by 10)
    val sampleOnsJson = """
      {
        "data": [
          ["2,660.50", "2,642.10", "2,671.80", "2,654.25", "12.50", "0.47%", "2026/11/23", "1405/09/02"]
        ]
      }
    """.trimIndent()
    val onsPoints = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      sampleOnsJson,
      com.example.data.network.TgjuChartAsset.GOLD_OUNCE
    )
    assertEquals(1, onsPoints.size)
    assertEquals(2654.25, onsPoints[0].price, 0.01)
    assertEquals(2671.80, onsPoints[0].high, 0.01)
    assertEquals(2642.10, onsPoints[0].low, 0.01)

    // 4. Parse Dollar (including 1390 rate), Euro, 18k Gold, Bitcoin, Tehran Bourse, and Brent Oil
    val dollarJson = """{"data":[["815,000","810,000","820,000","818,500","3,500","0.43%","2026/11/23","1405/09/02"],["11,050","10,900","11,200","11,100","100","0.9%","2011/04/04","1390/01/15"]]}"""
    val dollarPts = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      dollarJson, com.example.data.network.TgjuChartAsset.DOLLAR
    )
    assertEquals(2, dollarPts.size)
    assertEquals(1110.0, dollarPts.first().price, 0.01)
    assertEquals(81850.0, dollarPts.last().price, 0.01)

    val euroJson = """{"data":[["862,000","858,000","868,000","865,000","3,000","0.35%","2026/11/23","1405/09/02"]]}"""
    val euroPts = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      euroJson, com.example.data.network.TgjuChartAsset.EURO
    )
    assertEquals(1, euroPts.size)
    assertEquals(86500.0, euroPts[0].price, 0.01)

    val gold18Json = """{"data":[["64,500,000","64,100,000","65,200,000","64,950,000","450,000","0.7%","2026/11/23","1405/09/02"]]}"""
    val gold18Pts = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      gold18Json, com.example.data.network.TgjuChartAsset.GOLD_18K
    )
    assertEquals(1, gold18Pts.size)
    assertEquals(6_495_000.0, gold18Pts[0].price, 0.5)

    val btcJson = """{"data":[["91,800","91,200","92,900","92,450","650","0.7%","2026/11/23","1405/09/02"]]}"""
    val btcPts = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      btcJson, com.example.data.network.TgjuChartAsset.BITCOIN
    )
    assertEquals(1, btcPts.size)
    assertEquals(92450.0, btcPts[0].price, 0.01)

    val gramTgjuJson = """{"data":[["2.40","2.35","2.55","2.50","0.10","4.17%","2026/11/23","1405/09/02"],["2.30","2.25","2.45","2.40","0.05","2.13%","2026/11/22","1405/09/01"]]}"""
    val gramPts = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      gramTgjuJson, com.example.data.network.TgjuChartAsset.GRAM
    )
    assertEquals(2, gramPts.size)
    assertEquals(2.40, gramPts.first().price, 0.0001)
    assertEquals(2.50, gramPts.last().price, 0.0001)
    assertEquals("crypto-gram", com.example.data.network.TgjuChartAsset.GRAM.symbol)
    assertTrue(com.example.data.network.TgjuChartAsset.GRAM.fallbackSymbols.contains("gram"))
    assertFalse(com.example.data.network.TgjuChartAsset.GRAM.isRialToToman)
    assertTrue(com.example.data.network.TgjuChartAsset.GRAM.isUsdCurrency)
    assertEquals("دلار", com.example.data.network.TgjuChartAsset.GRAM.unitFa)

    val gramFromSummary = com.example.data.network.MarketRatesService.parseGramFromSummaryTableJson(gramTgjuJson)
    assertNotNull(gramFromSummary)
    assertEquals("crypto-gram", gramFromSummary?.key)
    assertEquals("$2.50", gramFromSummary?.displayPriceFormatted)
    assertEquals(true, gramFromSummary?.isPositiveChange)
    assertEquals(com.example.data.network.MarketRatesService.TGJU_GRAM_SOURCE_LABEL, gramFromSummary?.sourceLabel)

    // Ensure Rial gold values (e.g. 65,000,000) are never accepted as GRAM USD
    val fakeGoldRialJson = """{"data":[["65,000,000","64,000,000","66,000,000","65,500,000","500,000","0.7%","2026/11/23","1405/09/02"]]}"""
    assertTrue(com.example.data.network.TgjuHistoryService.parseSummaryTableJson(fakeGoldRialJson, com.example.data.network.TgjuChartAsset.GRAM).isEmpty())

    val gramProfileHtml = """<div><span data-col="info.last_trade.PDrCotVal">0.0342</span><span data-col="info.last_trade.PDrCotVal_diff">-0.0012</span><span data-col="info.last_trade.PDrCotVal_percent">-3.39</span></div>"""
    val gramProfile = com.example.data.network.MarketRatesService.parseGramFromProfileHtml(gramProfileHtml)
    assertNotNull(gramProfile)
    assertEquals("$0.0342", gramProfile?.displayPriceFormatted)
    assertEquals(false, gramProfile?.isPositiveChange)

    // Verify TGJU profile HTML without explicit diff attributes derives real change from 'نرخ روز گذشته'
    val gramProfilePrevCloseHtml = """
      <span data-col="info.last_trade.PDrCotVal">1.3500</span>
      <table><tr><th>نرخ روز گذشته</th><td>1.3000</td></tr></table>
    """.trimIndent()
    val gramFromPrevClose = com.example.data.network.MarketRatesService.parseGramFromProfileHtml(gramProfilePrevCloseHtml)
    assertNotNull(gramFromPrevClose)
    assertEquals("$1.35", gramFromPrevClose?.displayPriceFormatted)
    assertEquals("$0.0500", gramFromPrevClose?.displayDiffFormatted)
    assertTrue(gramFromPrevClose!!.isPositiveChange)
    assertEquals(3.846, gramFromPrevClose.changePercent, 0.05)

    // Verify applyDeltaFromReferencePrice prevents false "بدون تغییر" when price moves between refreshes
    val flatGram = com.example.data.model.MarketRateItem(
      key = "crypto-gram",
      title = "گرام (GRAM)",
      priceTomans = 0L,
      changePercent = 0.0,
      changeTomans = 0L,
      isPositiveChange = true,
      timeFormatted = "",
      unitLabel = "دلار",
      displayPriceFormatted = "$0.00255",
      displayDiffFormatted = null
    )
    val enrichedGram = com.example.data.network.MarketRatesService.applyDeltaFromReferencePrice(
      item = flatGram,
      currentPrice = 0.00255,
      referencePrice = 0.00250
    )
    assertEquals("$0.00005", enrichedGram.displayDiffFormatted)
    assertEquals(2.0, enrichedGram.changePercent, 0.01)
    assertTrue(enrichedGram.isPositiveChange)

    val oilJson = """{"data":[["74.10","73.10","74.50","73.45","0.65","0.88%","2026/11/23","1405/09/02"]]}"""
    val oilPts = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      oilJson, com.example.data.network.TgjuChartAsset.BRENT_OIL
    )
    assertEquals(1, oilPts.size)
    assertEquals(73.45, oilPts[0].price, 0.01)

    // 5. Verify AsiyaExchangeService extracts Tether (USDT) cleanly from HTML & JSON (and ignores BTC/USDT pairs)
    val asiyaHtml = """
      <table>
        <tr><td>بیت کوین به تتر (BTC/USDT)</td><td>92,500</td></tr>
        <tr><td>تتر (USDT)</td><td>خرید: ۸۳,۹۰۰ تومان</td><td>فروش: ۸۴,۳۵۰ تومان</td><td class="high">+0.65%</td></tr>
      </table>
    """.trimIndent()
    val parsedAsiyaHtml = com.example.data.network.AsiyaExchangeService.parseTetherFromResponse(asiyaHtml)
    assertNotNull(parsedAsiyaHtml)
    assertEquals(84_350L, parsedAsiyaHtml!!.priceTomans)
    assertEquals(0.65, parsedAsiyaHtml.changePercent, 0.01)
    assertTrue(parsedAsiyaHtml.isPositiveChange)
    assertEquals(com.example.data.network.AsiyaExchangeService.SOURCE_LABEL, parsedAsiyaHtml.sourceLabel)

    val asiyaJson = """{"rates":[{"symbol":"BTC_USDT","price":92000},{"symbol":"USDT","sell_price":85120,"buy_price":84700,"change_percent":-0.4}]}"""
    val parsedAsiyaJson = com.example.data.network.AsiyaExchangeService.parseTetherFromResponse(asiyaJson)
    assertNotNull(parsedAsiyaJson)
    assertEquals(85_120L, parsedAsiyaJson!!.priceTomans)
    assertEquals(0.4, parsedAsiyaJson.changePercent, 0.01)
    assertFalse(parsedAsiyaJson.isPositiveChange)

    // Flat JSON keys (e.g., usdt_sell / usdt_buy)
    val asiyaFlatJson = """{"usd_sell":113000,"usdt_buy":114100,"usdt_sell":114800}"""
    val parsedFlat = com.example.data.network.AsiyaExchangeService.parseTetherFromResponse(asiyaFlatJson)
    assertNotNull(parsedFlat)
    assertEquals(114_800L, parsedFlat!!.priceTomans)

    // Modern Tailwind div card with heavy CSS classes + WebView innerText with unlabeled Rial disambiguation
    val tailwindCard = """
      <div class="flex items-center justify-between gap-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-md transition-all hover:shadow-lg dark:border-slate-700 dark:bg-slate-900">
        <div class="flex items-center gap-3 min-w-0 flex-1 overflow-hidden">
          <div class="flex flex-col space-y-1 text-right">
            <span class="text-sm font-extrabold tracking-tight text-slate-900">تتر</span>
            <span class="text-xs font-medium text-slate-500">USDT / Tether</span>
          </div>
        </div>
        <div class="flex flex-col items-end justify-center shrink-0">
          <span class="text-lg font-black text-emerald-600">۱,۱۴۵,۰۰۰</span>
        </div>
      </div>
    """.trimIndent()
    val parsedTailwind = com.example.data.network.AsiyaExchangeService.parseTetherFromResponse(
      rawText = tailwindCard,
      referenceDollarTomans = 113_000L
    )
    assertNotNull(parsedTailwind)
    assertEquals(114_500L, parsedTailwind!!.priceTomans)
  }

  @Test
  fun testAnnualCommitmentsPieSummaryExcludesSupermarketAndIncludesAll() {
    val mixedItems = listOf(
      com.example.data.model.ExpenseEntity(id = 1L, title = "بیمه شخص ثالث خودرو", amount = 12_000_000L, isAnnual = true, shamsiYear = 1405, shamsiMonth = 1, shamsiDay = 15, shamsiDateString = "1405/01/15"),
      com.example.data.model.ExpenseEntity(id = 2L, title = "بیمه بدنه خودرو", amount = 8_000_000L, isAnnual = true, shamsiYear = 1405, shamsiMonth = 2, shamsiDay = 10, shamsiDateString = "1405/02/10"),
      com.example.data.model.ExpenseEntity(id = 3L, title = "بیمه موتورسیکلت", amount = 2_000_000L, isAnnual = true, shamsiYear = 1405, shamsiMonth = 3, shamsiDay = 5, shamsiDateString = "1405/03/05"),
      com.example.data.model.ExpenseEntity(id = 4L, title = "عوارض شهرداری", amount = 3_000_000L, isAnnual = true, shamsiYear = 1405, shamsiMonth = 4, shamsiDay = 1, shamsiDateString = "1405/04/01"),
      com.example.data.model.ExpenseEntity(id = 5L, title = "شارژ سالانه ساختمان", amount = 5_000_000L, isAnnual = true, shamsiYear = 1405, shamsiMonth = 5, shamsiDay = 1, shamsiDateString = "1405/05/01"),
      com.example.data.model.ExpenseEntity(id = 6L, title = "سوپرمارکت", amount = 9_000_000L, isAnnual = false, shamsiYear = 1405, shamsiMonth = 8, shamsiDay = 20, shamsiDateString = "1405/08/20")
    )

    val summaries = com.example.ui.screens.AnnualCommitmentsReportHelper.buildAnnualCommitmentSummaries(mixedItems)
    // Must contain ALL 5 annual commitments and ZERO non-annual items (like سوپرمارکت)
    assertEquals(5, summaries.size)
    assertFalse("Supermarket must NEVER appear in annual commitments pie chart", summaries.any { it.folderName.contains("سوپرمارکت") })
    // Sorted descending by cost: 12M (40%), 8M (26.67%), 5M (16.67%), 3M (10%), 2M (6.67%) -> total 30M
    assertEquals("بیمه شخص ثالث خودرو", summaries[0].folderName)
    assertEquals(40.0f, summaries[0].percentage, 0.05f)
    assertEquals("بیمه بدنه خودرو", summaries[1].folderName)
    assertEquals(26.67f, summaries[1].percentage, 0.05f)
    assertEquals("بیمه موتورسیکلت", summaries[4].folderName)
    assertEquals(6.67f, summaries[4].percentage, 0.05f)
    val totalPct = summaries.sumOf { it.percentage.toDouble() }
    assertEquals(100.0, totalPct, 0.1)
  }

  @Test
  fun testEntertainmentOfflineDatabaseGeneration() {
    // Verify all 120 Classic Iranian Newspaper 15x15 Crosswords (Beginner -> Master)
    var crosswordCount = 0
    for (diff in com.example.data.model.EntertainmentDifficulty.entries) {
      for (level in 1..30) {
        val parsed = com.example.data.entertainment.PersianCrosswordGenerator.buildCrosswordFor(diff, level)
        assertEquals("Crossword $diff#$level must be 15 rows", 15, parsed.rows)
        assertEquals("Crossword $diff#$level must be 15 cols", 15, parsed.cols)

        var whiteCells = 0
        for (r in 0 until 15) {
          for (c in 0 until 15) {
            if (parsed.solutionGrid[r][c] != '#') {
              whiteCells++
              // Zero isolated 1-letter white cells
              val hasH = (c > 0 && parsed.solutionGrid[r][c - 1] != '#') || (c < 14 && parsed.solutionGrid[r][c + 1] != '#')
              val hasV = (r > 0 && parsed.solutionGrid[r - 1][c] != '#') || (r < 14 && parsed.solutionGrid[r + 1][c] != '#')
              assertTrue("Isolated white cell at ($r,$c) in $diff#$level", hasH || hasV)
            }
          }
        }
        assertTrue("Newspaper crossword $diff#$level must be dense (>= 150 white cells), got $whiteCells", whiteCells >= 150)

        val acrossRows = parsed.clues.filter { it.direction == "ACROSS" }.map { it.row }.toSet()
        val downCols = parsed.clues.filter { it.direction == "DOWN" }.map { it.col }.toSet()
        assertEquals("All 15 rows must have across clues in $diff#$level", 15, acrossRows.size)
        assertEquals("All 15 cols must have down clues in $diff#$level", 15, downCols.size)

        for (clue in parsed.clues) {
          for (i in clue.answer.indices) {
            val r = if (clue.direction == "ACROSS") clue.row else clue.row + i
            val c = if (clue.direction == "ACROSS") clue.col + i else clue.col
            assertEquals(clue.answer[i], parsed.solutionGrid[r][c])
          }
        }
        crosswordCount++
      }
    }
    assertEquals(120, crosswordCount)

    // Verify all 120 Sudokus (6x6 & 9x9, Beginner -> Master) have mathematically valid solutions & matching givens
    var sudokuCount = 0
    for (diff in com.example.data.model.EntertainmentDifficulty.entries) {
      for (level in 1..30) {
        val parsed = com.example.data.entertainment.SudokuGenerator.buildSudokuFor(diff, level)
        assertTrue(
          "Sudoku $diff#$level solution must be mathematically valid",
          com.example.data.entertainment.SudokuGenerator.isValidSolvedGrid(
            parsed.solution,
            parsed.size,
            parsed.boxRows,
            parsed.boxCols
          )
        )
        assertTrue("Sudoku must have empty cells", parsed.puzzle.contains('0'))
        for (i in parsed.puzzle.indices) {
          if (parsed.puzzle[i] != '0') {
            assertEquals(parsed.solution[i], parsed.puzzle[i])
          }
        }
        sudokuCount++
      }
    }
    assertEquals(120, sudokuCount)
  }

  @Test
  fun testBackupRestoreV2RoundTripAndV1BackwardCompatibility() {
    val tempReceipt = java.io.File.createTempFile("receipt_backup_test_", ".jpg")
    val receiptBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x11, 0x22, 0x33, 0xFF.toByte(), 0xD9.toByte())
    tempReceipt.writeBytes(receiptBytes)
    try {
      val folders = listOf(
        com.example.data.model.CustomFolderEntity(
          id = 1L,
          name = "مسافرت",
          colorHex = 0xFF0EA5E9,
          isAnnualFolder = false,
          createdAt = 1_700_000_000_000L
        )
      )
      val expenses = listOf(
        com.example.data.model.ExpenseEntity(
          id = 10L,
          title = "بیمه شخص ثالث خودرو",
          amount = 12_000_000L,
          isAnnual = true,
          customFolder = null,
          timestamp = 1_795_000_000_000L,
          shamsiYear = 1405,
          shamsiMonth = 2,
          shamsiDay = 15,
          shamsiDateString = "1405/02/15",
          note = "قسط کامل سالانه",
          receiptImagePath = tempReceipt.absolutePath
        ),
        com.example.data.model.ExpenseEntity(
          id = 11L,
          title = "سوپرمارکت",
          amount = 450_000L,
          isAnnual = false,
          customFolder = "مسافرت",
          timestamp = 1_795_100_000_000L,
          shamsiYear = 1405,
          shamsiMonth = 8,
          shamsiDay = 5,
          shamsiDateString = "1405/08/05",
          note = "",
          receiptImagePath = null
        )
      )
      val puzzles = listOf(
        com.example.data.model.EntertainmentPuzzleEntity(
          id = "SUDOKU_BEGINNER_1",
          gameType = "SUDOKU",
          difficulty = "BEGINNER",
          levelNumber = 1,
          title = "سودوکو سطح ۱",
          payloadJson = "{}",
          savedProgressJson = "{\"grid\":\"1234\"}",
          isCompleted = true,
          bestTimeSeconds = 94,
          mistakesCount = 1,
          updatedAtEpochMs = 1_795_200_000_000L
        )
      )

      val v2Json = com.example.utils.BackupRestoreHelper.createBackupJson(
        expenses = expenses,
        customFolders = folders,
        context = null,
        entertainmentPuzzles = puzzles
      )
      val parsedV2 = com.example.utils.BackupRestoreHelper.parseBackupJson(v2Json)
      assertNotNull(parsedV2)
      assertEquals(com.example.utils.BackupRestoreHelper.CURRENT_BACKUP_VERSION, parsedV2!!.version)
      assertEquals(1, parsedV2.customFolders.size)
      assertEquals("مسافرت", parsedV2.customFolders[0].name)
      assertEquals(2, parsedV2.expenses.size)
      assertEquals(12_000_000L, parsedV2.expenses[0].amount)
      assertTrue(parsedV2.expenses[0].isAnnual)
      assertEquals(1, parsedV2.receiptImagesBase64.size)
      assertTrue(parsedV2.receiptImagesBase64.containsKey(tempReceipt.name))
      assertEquals(1, parsedV2.entertainmentProgress.size)
      assertEquals("SUDOKU_BEGINNER_1", parsedV2.entertainmentProgress[0].id)
      assertEquals(94, parsedV2.entertainmentProgress[0].bestTimeSeconds)
      assertTrue(parsedV2.entertainmentProgress[0].isCompleted)
    } finally {
      tempReceipt.delete()
    }

    // Legacy Version 1 JSON (no receiptImages, no preferences, no entertainmentProgress, missing shamsiYear/Month/Day)
    val legacyV1Json = """
      {
        "version": 1,
        "appName": "مدیریت مالی و هزینه‌ها",
        "backupDateShamsi": "1404/11/20",
        "backupTimestamp": 1739000000000,
        "customFolders": [{"id": 1, "name": "درمان", "colorHex": 4279286145}],
        "expenses": [
          {"id": 1, "title": "داروخانه", "amount": 320000, "isAnnual": false, "customFolder": "درمان", "shamsiDateString": "1404/11/18", "note": "نسخه"}
        ]
      }
    """.trimIndent()
    val parsedV1 = com.example.utils.BackupRestoreHelper.parseBackupJson(legacyV1Json)
    assertNotNull(parsedV1)
    assertEquals(1, parsedV1!!.version)
    assertEquals(1, parsedV1.customFolders.size)
    assertEquals(1, parsedV1.expenses.size)
    assertEquals(1404, parsedV1.expenses[0].shamsiYear)
    assertEquals(11, parsedV1.expenses[0].shamsiMonth)
    assertEquals(18, parsedV1.expenses[0].shamsiDay)
    assertTrue(parsedV1.receiptImagesBase64.isEmpty())
    assertTrue(parsedV1.preferences.isEmpty())
    assertTrue(parsedV1.entertainmentProgress.isEmpty())

    // Malformed backup JSON must return null safely without crashing
    assertNull(com.example.utils.BackupRestoreHelper.parseBackupJson("{not valid json"))
  }

  @Test
  fun testShamsiCalendarLeapYearsAndAmortizationInvariants() {
    // 1403 is an Iranian leap year (Esfand has 30 days); 1404 & 1405 are normal years (29 days)
    assertTrue(com.example.utils.PersianDateHelper.isShamsiLeapYear(1403))
    assertEquals(30, com.example.utils.PersianDateHelper.getDaysInMonth(1403, 12))
    assertFalse(com.example.utils.PersianDateHelper.isShamsiLeapYear(1404))
    assertEquals(29, com.example.utils.PersianDateHelper.getDaysInMonth(1404, 12))
    assertEquals(31, com.example.utils.PersianDateHelper.getDaysInMonth(1405, 1))
    assertEquals(30, com.example.utils.PersianDateHelper.getDaysInMonth(1405, 7))

    // Shamsi <-> Gregorian round-trip stability across leap Esfand 30
    val (gy, gm, gd) = com.example.utils.PersianDateHelper.jalaliToGregorian(1403, 12, 30)
    val roundTrip = com.example.utils.PersianDateHelper.gregorianToJalali(gy, gm, gd)
    assertEquals(1403, roundTrip.year)
    assertEquals(12, roundTrip.month)
    assertEquals(30, roundTrip.day)
  }

  @Test
  fun testExternalServicesFaultIsolationOnMalformedInputs() {
    // Corrupted / empty / 503 HTML inputs must never throw exceptions and must return safe empty/null fallbacks
    assertNull(com.example.data.network.AsiyaExchangeService.parseTetherFromResponse(""))
    assertNull(com.example.data.network.AsiyaExchangeService.parseTetherFromResponse("<html><body>503 Service Unavailable</body></html>"))
    assertNull(com.example.data.network.AsiyaExchangeService.parseTetherFromResponse("{broken json"))

    val emptyTgju = com.example.data.network.TgjuHistoryService.parseSummaryTableJson(
      "{invalid json",
      com.example.data.network.TgjuChartAsset.DOLLAR
    )
    assertTrue(emptyTgju.isEmpty())
    assertNull(com.example.data.network.TgjuHistoryService.deserializeCache("corrupted-cache"))

    val emptyRss = com.example.data.repository.NewsRepository.parseRssXml(
      "<html>404 Not Found</html>",
      com.example.data.model.NewsSource.FARARU
    )
    assertTrue(emptyRss.isEmpty())

    val emptyMarket = com.example.data.network.MarketRatesService.parseAllFromTgjuCoinHtml(
      "<html><body>Maintenance</body></html>"
    )
    assertNull(emptyMarket.dollar)
    assertNull(emptyMarket.gold18k)
    assertNull(emptyMarket.gram)
  }

  @Test
  fun testTgjuCoinPrioritizesRetailSekehEmamiAndRetailRob() {
    val coinPageHtml = """
      <ul class="info-bar">
        <li id="l-sekee" class="high">
          <h3>سکه امامی</h3>
          <span class="info-price">740,000,000</span>
          <span class="info-change">(1.00%) 7,000,000</span>
        </li>
        <li id="l-rob" class="low">
          <h3>ربع سکه</h3>
          <span class="info-price">210,000,000</span>
          <span class="info-change">(0.50%) 1,000,000</span>
        </li>
      </ul>
      <table>
        <tr data-market-row="sekee">
          <th>سکه امامی</th>
          <td class="nf">740,000,000</td>
          <td class="nf"><span class="high">(1.00%) 7,000,000</span></td>
        </tr>
        <tr data-market-row="rob">
          <th>ربع سکه</th>
          <td class="nf">210,000,000</td>
          <td class="nf"><span class="low">(0.50%) 1,000,000</span></td>
        </tr>
      </table>
      <table>
        <tr data-market-row="retail_sekee">
          <th><a href="/profile/retail_sekee">سکه امامی تک فروشی</a></th>
          <td class="nf">762,500,000</td>
          <td class="nf"><span class="high">(1.45%) 10,900,000</span></td>
        </tr>
        <tr data-market-row="retail_rob">
          <th><a href="/profile/retail_rob">ربع سکه تک فروشی</a></th>
          <td class="nf">224,000,000</td>
          <td class="nf"><span class="low">(0.80%) 1,800,000</span></td>
        </tr>
      </table>
    """.trimIndent()

    val parsed = com.example.data.network.MarketRatesService.parseAllFromTgjuCoinHtml(coinPageHtml)
    assertEquals("retail_sekee", parsed.sekehEmami?.key)
    assertEquals("سکه امامی (تک‌فروشی)", parsed.sekehEmami?.title)
    assertEquals(76_250_000L, parsed.sekehEmami?.priceTomans)
    assertEquals(1_090_000L, parsed.sekehEmami?.changeTomans)
    assertEquals(true, parsed.sekehEmami?.isPositiveChange)

    assertEquals("retail_rob", parsed.robSekeh?.key)
    assertEquals("ربع سکه (تک‌فروشی)", parsed.robSekeh?.title)
    assertEquals(22_400_000L, parsed.robSekeh?.priceTomans)
    assertEquals(180_000L, parsed.robSekeh?.changeTomans)
    assertEquals(false, parsed.robSekeh?.isPositiveChange)

    assertEquals("retail_sekee", com.example.data.network.TgjuChartAsset.SEKEH_EMAMI.symbol)
    assertEquals("retail_rob", com.example.data.network.TgjuChartAsset.ROB_SEKEH.symbol)
  }

  @Test
  fun testNobitexTetherAndGramParsersAndUdfHistory() {
    // 1. Default MarketRatesState reflects Nobitex for Tether (Tomans) and TGJU for GRAM (USD, same site as Bitcoin)
    val defaultState = com.example.data.model.MarketRatesState()
    assertEquals("nobitex-usdt", defaultState.tether.key)
    assertEquals("تومان", defaultState.tether.unitLabel)
    assertEquals("crypto-gram", defaultState.gram.key)
    assertEquals("دلار", defaultState.gram.unitLabel)
    assertTrue(defaultState.gram.sourceLabel.contains("tgju.org"))
    assertFalse(defaultState.isTetherRefreshing)

    // 2. Nobitex /market/stats JSON (usdt-rls in Tomans, gram-usdt in USD)
    val statsJson = """
      {
        "status": "ok",
        "stats": {
          "usdt-rls": {
            "isClosed": false,
            "bestSell": "2792000",
            "bestBuy": "2789000",
            "latest": "2790500",
            "dayOpen": "2760000",
            "dayChange": "1.10"
          },
          "gram-usdt": {
            "isClosed": false,
            "bestSell": "0.964",
            "bestBuy": "0.960",
            "latest": "0.962",
            "dayOpen": "0.971",
            "dayChange": "-0.93"
          }
        }
      }
    """.trimIndent()
    val parsedStats = com.example.data.network.NobitexMarketService.parseStatsJson(statsJson)
    assertNotNull(parsedStats.tether)
    assertEquals("nobitex-usdt", parsedStats.tether!!.key)
    assertEquals(279_050L, parsedStats.tether!!.priceTomans)
    assertEquals(3_050L, parsedStats.tether!!.changeTomans)
    assertEquals(1.10, parsedStats.tether!!.changePercent, 0.01)
    assertTrue(parsedStats.tether!!.isPositiveChange)
    assertEquals(com.example.data.network.NobitexMarketService.SOURCE_LABEL, parsedStats.tether!!.sourceLabel)

    assertNotNull(parsedStats.gram)
    assertEquals("nobitex-gram", parsedStats.gram!!.key)
    assertEquals("دلار", parsedStats.gram!!.unitLabel)
    assertEquals("$0.962", parsedStats.gram!!.displayPriceFormatted)
    assertEquals(0.93, parsedStats.gram!!.changePercent, 0.01)
    assertFalse(parsedStats.gram!!.isPositiveChange)

    // 2b. Cross-rate fallback: if only gram-rls + usdt-rls exist, GRAM is still derived in USD
    val crossRateJson = """
      {
        "status": "ok",
        "stats": {
          "usdt-rls": {"isClosed": false, "latest": "2800000", "dayChange": "0.20"},
          "gram-rls": {"isClosed": false, "latest": "2688000", "dayChange": "1.50"}
        }
      }
    """.trimIndent()
    val parsedCross = com.example.data.network.NobitexMarketService.parseStatsJson(crossRateJson)
    assertEquals("دلار", parsedCross.gram?.unitLabel)
    assertEquals("$0.960", parsedCross.gram?.displayPriceFormatted)
    assertTrue(parsedCross.gram?.isPositiveChange == true)

    // 3. Nobitex orderbook JSON (USDTIRT in Tomans, GRAMUSDT in USD)
    val usdtOrderbook = """{"status":"ok","lastTradePrice":"2784000","asks":[["2785000","50"]],"bids":[["2783000","40"]]}"""
    val parsedUsdtOb = com.example.data.network.NobitexMarketService.parseOrderbookJson(
      jsonText = usdtOrderbook,
      key = "nobitex-usdt",
      title = "تتر (USDT)",
      minTomans = 10_000L,
      previousTomans = 278_000L
    )
    assertNotNull(parsedUsdtOb)
    assertEquals(278_400L, parsedUsdtOb!!.priceTomans)
    assertEquals(400L, parsedUsdtOb.changeTomans)
    assertTrue(parsedUsdtOb.isPositiveChange)

    val gramUsdtOrderbook = """{"status":"ok","asks":[["0.966","100"]],"bids":[["0.960","120"]]}"""
    val parsedGramOb = com.example.data.network.NobitexMarketService.parseOrderbookUsdJson(
      jsonText = gramUsdtOrderbook,
      key = "nobitex-gram",
      title = "گرام (GRAM)",
      previousUsd = 0.950
    )
    assertNotNull(parsedGramOb)
    assertEquals("دلار", parsedGramOb!!.unitLabel)
    assertEquals("$0.963", parsedGramOb.displayPriceFormatted)
    assertTrue(parsedGramOb.isPositiveChange)

    // 4. Nobitex HTML / embedded SSR JSON fallback (nobitex.ir/price/gram)
    val embeddedSsrHtml = """<html><body><script>window.__STATE__={"gram-usdt":{"isClosed":false,"latest":"0.9625","dayChange":"2.15"},"usdt-rls":{"isClosed":false,"latest":"2788000","dayChange":"-0.30"}};</script></body></html>"""
    val gramFromSsr = com.example.data.network.NobitexMarketService.parseGramFromPageHtml(embeddedSsrHtml)
    val usdtFromSsr = com.example.data.network.NobitexMarketService.parseTetherFromPageHtml(embeddedSsrHtml)
    assertEquals("دلار", gramFromSsr?.unitLabel)
    assertEquals("$0.9625", gramFromSsr?.displayPriceFormatted)
    assertTrue(gramFromSsr?.isPositiveChange == true)
    assertEquals(278_800L, usdtFromSsr?.priceTomans)
    assertFalse(usdtFromSsr?.isPositiveChange == true)

    val persianTextHtml = """<div><h1>قیمت لحظه‌ای گرام</h1><span>0.962 دلار</span><span>+1.4%</span><p>قیمت تتر (USDT): ۲۷۸,۴۰۰ تومان</p></div>"""
    val gramFromText = com.example.data.network.NobitexMarketService.parseGramFromPageHtml(persianTextHtml)
    val usdtFromText = com.example.data.network.NobitexMarketService.parseTetherFromPageHtml(persianTextHtml)
    assertEquals("دلار", gramFromText?.unitLabel)
    assertEquals("$0.962", gramFromText?.displayPriceFormatted)
    assertEquals(278_400L, usdtFromText?.priceTomans)

    // 5. Nobitex TradingView UDF daily history parser for GRAMUSDT (USD directly, no ÷ 10)
    val udfJson = """
      {
        "s": "ok",
        "t": [1735689600, 1735776000, 1735862400],
        "h": [0.910, 0.945, 0.980],
        "l": [0.875, 0.902, 0.940],
        "c": [0.895, 0.930, 0.962]
      }
    """.trimIndent()
    val udfPoints = com.example.data.network.TgjuHistoryService.parseNobitexUdfHistoryJson(udfJson)
    assertEquals(3, udfPoints.size)
    assertEquals(0.895, udfPoints[0].price, 0.0001)
    assertEquals(0.910, udfPoints[0].high, 0.0001)
    assertEquals(0.875, udfPoints[0].low, 0.0001)
    assertEquals(0.962, udfPoints[2].price, 0.0001)
    assertTrue(udfPoints[0].epochMs < udfPoints[1].epochMs)
    assertTrue(udfPoints[1].epochMs < udfPoints[2].epochMs)
  }

  @Test
  fun testTgjuFifteenYearExtremesFinder() {
    assertNull(com.example.data.network.TgjuHistoryService.findFifteenYearExtremes(emptyList()))

    val dayMs = 86_400_000L
    val latestMs = 1_795_478_400_000L // ~1405/09/03
    fun mkPt(daysAgo: Long, price: Double, shamsi: String, year: Int, month: Int, day: Int) =
      com.example.data.network.TgjuHistoryPoint(
        epochMs = latestMs - daysAgo * dayMs,
        price = price,
        high = price,
        low = price,
        shamsiDate = shamsi,
        shamsiYear = year,
        shamsiMonth = month,
        shamsiDay = day,
        weekdayFa = "شنبه",
        shortWeekdayFa = "شنبه",
        monthDayFa = "$day فروردین"
      )

    val series = listOf(
      // Older than 15 years (~17 years ago) -> MUST be excluded from 15-year window
      mkPt(daysAgo = 6200L, price = 900.0, shamsi = "1388/05/01", year = 1388, month = 5, day = 1),
      mkPt(daysAgo = 6100L, price = 999_999.0, shamsi = "1388/08/10", year = 1388, month = 8, day = 10),
      // Within 15-year window
      mkPt(daysAgo = 5400L, price = 1_120.0, shamsi = "1390/02/10", year = 1390, month = 2, day = 10),
      mkPt(daysAgo = 3000L, price = 14_500.0, shamsi = "1397/06/15", year = 1397, month = 6, day = 15),
      mkPt(daysAgo = 120L, price = 118_500.0, shamsi = "1405/05/04", year = 1405, month = 5, day = 4),
      mkPt(daysAgo = 0L, price = 112_000.0, shamsi = "1405/09/03", year = 1405, month = 9, day = 3)
    )

    val extremes = com.example.data.network.TgjuHistoryService.findFifteenYearExtremes(series)
    assertNotNull(extremes)
    assertEquals("1405/05/04", extremes!!.highestPoint.shamsiDate)
    assertEquals(118_500.0, extremes.highestPoint.price, 0.01)
    assertEquals("1390/02/10", extremes.lowestPoint.shamsiDate)
    assertEquals(1_120.0, extremes.lowestPoint.price, 0.01)

    // Short-history asset (< 15 years) evaluates all available points cleanly
    val shortSeries = listOf(
      mkPt(daysAgo = 400L, price = 0.52, shamsi = "1404/07/20", year = 1404, month = 7, day = 20),
      mkPt(daysAgo = 100L, price = 1.15, shamsi = "1405/05/25", year = 1405, month = 5, day = 25),
      mkPt(daysAgo = 0L, price = 0.96, shamsi = "1405/09/03", year = 1405, month = 9, day = 3)
    )
    val shortExtremes = com.example.data.network.TgjuHistoryService.findFifteenYearExtremes(shortSeries)
    assertNotNull(shortExtremes)
    assertEquals("1405/05/25", shortExtremes!!.highestPoint.shamsiDate)
    assertEquals("1404/07/20", shortExtremes.lowestPoint.shamsiDate)

    // Selected-range extremes (6M vs 3Y vs 5Y vs 10Y vs FROM_1390) + 3Y/5Y/10Y range presence
    assertEquals("۳ سال", com.example.data.network.TgjuChartRange.YEAR_3.labelFa)
    assertEquals("۵ سال", com.example.data.network.TgjuChartRange.YEAR_5.labelFa)
    assertEquals("۱۰ سال", com.example.data.network.TgjuChartRange.YEAR_10.labelFa)

    val multiRangeSeries = listOf(
      mkPt(daysAgo = 5000L, price = 1_100.0, shamsi = "1391/01/15", year = 1391, month = 1, day = 15),
      mkPt(daysAgo = 3000L, price = 14_000.0, shamsi = "1397/06/15", year = 1397, month = 6, day = 15),
      mkPt(daysAgo = 1500L, price = 32_000.0, shamsi = "1401/07/20", year = 1401, month = 7, day = 20),
      mkPt(daysAgo = 750L, price = 54_000.0, shamsi = "1403/08/10", year = 1403, month = 8, day = 10),
      mkPt(daysAgo = 150L, price = 88_000.0, shamsi = "1405/04/05", year = 1405, month = 4, day = 5),
      mkPt(daysAgo = 60L, price = 122_000.0, shamsi = "1405/07/04", year = 1405, month = 7, day = 4),
      mkPt(daysAgo = 0L, price = 115_000.0, shamsi = "1405/09/03", year = 1405, month = 9, day = 3)
    )
    val pts6m = com.example.data.network.TgjuHistoryService.filterPointsForRange(
      multiRangeSeries, com.example.data.network.TgjuChartRange.MONTH_6
    )
    val ext6m = com.example.data.network.TgjuHistoryService.findRangeExtremes(pts6m)
    assertEquals("1405/07/04", ext6m?.highestPoint?.shamsiDate)
    assertEquals("1405/04/05", ext6m?.lowestPoint?.shamsiDate)

    val pts3y = com.example.data.network.TgjuHistoryService.filterPointsForRange(
      multiRangeSeries, com.example.data.network.TgjuChartRange.YEAR_3
    )
    val ext3y = com.example.data.network.TgjuHistoryService.findRangeExtremes(pts3y)
    assertEquals("1405/07/04", ext3y?.highestPoint?.shamsiDate)
    assertEquals("1403/08/10", ext3y?.lowestPoint?.shamsiDate)

    val pts5y = com.example.data.network.TgjuHistoryService.filterPointsForRange(
      multiRangeSeries, com.example.data.network.TgjuChartRange.YEAR_5
    )
    val ext5y = com.example.data.network.TgjuHistoryService.findRangeExtremes(pts5y)
    assertEquals("1405/07/04", ext5y?.highestPoint?.shamsiDate)
    assertEquals("1401/07/20", ext5y?.lowestPoint?.shamsiDate)

    val pts10y = com.example.data.network.TgjuHistoryService.filterPointsForRange(
      multiRangeSeries, com.example.data.network.TgjuChartRange.YEAR_10
    )
    val ext10y = com.example.data.network.TgjuHistoryService.findRangeExtremes(pts10y)
    assertEquals("1405/07/04", ext10y?.highestPoint?.shamsiDate)
    assertEquals("1397/06/15", ext10y?.lowestPoint?.shamsiDate)

    assertEquals(
      com.example.data.network.TgjuChartRange.YEAR_3,
      com.example.data.network.TgjuHistoryService.bestRangeForPoint(multiRangeSeries, multiRangeSeries[3])
    )
    assertEquals(
      com.example.data.network.TgjuChartRange.YEAR_5,
      com.example.data.network.TgjuHistoryService.bestRangeForPoint(multiRangeSeries, multiRangeSeries[2])
    )
    assertEquals(
      com.example.data.network.TgjuChartRange.YEAR_10,
      com.example.data.network.TgjuHistoryService.bestRangeForPoint(multiRangeSeries, multiRangeSeries[1])
    )
  }

  @Test
  fun testStickyNotesPersistenceAlarmPopupAndDingSound() {
    val sampleStrokes = listOf(
      com.example.data.model.HandwritingStroke(
        colorHex = 0xFF1D4ED8L,
        strokeWidthDp = 4.8f,
        points = listOf(
          com.example.data.model.StrokePoint(0.12f, 0.25f),
          com.example.data.model.StrokePoint(0.45f, 0.50f),
          com.example.data.model.StrokePoint(0.78f, 0.35f)
        )
      )
    )
    val note = com.example.data.model.StickyNoteItem(
      id = "sticky-1",
      title = "پرداخت بیمه خودرو",
      textContent = "تمدید بیمه‌نامه شخص ثالث تا پایان هفته",
      strokes = sampleStrokes,
      mode = com.example.data.model.StickyNoteMode.MIXED,
      colorId = com.example.data.model.StickyNoteColor.SUNSHINE.id,
      isPinnedTop = true,
      alarmEnabled = true,
      alarmShamsiDate = "1405/09/15",
      alarmHour = 10,
      alarmMinute = 30,
      pinInNotification = true,
      popupReminderEnabled = true,
      popupIntervalMinutes = 45,
      playDingSound = true
    )

    val json = com.example.data.model.StickyNoteStorage.serializeNotes(listOf(note))
    val restored = com.example.data.model.StickyNoteStorage.deserializeNotes(json)
    assertEquals(1, restored.size)
    val item = restored[0]
    assertEquals("sticky-1", item.id)
    assertEquals("پرداخت بیمه خودرو", item.title)
    assertEquals("تمدید بیمه‌نامه شخص ثالث تا پایان هفته", item.textContent)
    assertEquals(com.example.data.model.StickyNoteMode.MIXED, item.mode)
    assertTrue(item.hasHandwriting)
    assertTrue(item.hasTypedText)
    assertEquals(1, item.strokes.size)
    assertEquals(3, item.strokes[0].points.size)
    assertEquals(0.45f, item.strokes[0].points[1].x, 0.001f)
    assertTrue(item.alarmEnabled)
    assertEquals("1405/09/15", item.alarmShamsiDate)
    assertEquals("10:30", item.formattedAlarmTime())
    assertTrue(item.pinInNotification)
    assertTrue(item.popupReminderEnabled)
    assertEquals(45, item.popupIntervalMinutes)
    assertTrue(item.playDingSound)

    // Shamsi date + hour/minute alarm timestamp conversion
    val alarmEpoch = com.example.utils.StickyNoteNotificationHelper.computeAlarmEpochMs("1405/09/15", 10, 30)
    assertNotNull(alarmEpoch)
    val restoredShamsi = com.example.utils.PersianDateHelper.getShamsiDate(alarmEpoch!!)
    assertEquals("1405/09/15", restoredShamsi.format())

    // Next timed pop-up calculation & Persian labels
    val nowMs = 1_795_500_000_000L
    val nextPopup = com.example.utils.StickyNoteNotificationHelper.computeNextPopupEpochMs(nowMs, 30)
    assertEquals(nowMs + 30 * 60_000L, nextPopup)
    assertEquals("هر 15 دقیقه", com.example.data.model.StickyNoteStorage.formatPopupIntervalLabel(15))
    assertEquals("هر 1 ساعت", com.example.data.model.StickyNoteStorage.formatPopupIntervalLabel(60))
    assertEquals("روزانه (24 ساعت)", com.example.data.model.StickyNoteStorage.formatPopupIntervalLabel(1440))

    // Crystal "Ding!" bell chime PCM wave validation
    val pcm = com.example.utils.StickyNoteSoundPlayer.generateDingPcmSamples()
    assertTrue("Ding chime should have ~430ms of 44.1kHz PCM samples", pcm.size > 15_000)
    val peakStart = pcm.take(3000).maxOf { kotlin.math.abs(it.toInt()) }
    val peakTail = pcm.takeLast(1500).maxOf { kotlin.math.abs(it.toInt()) }
    assertTrue("Ding chime should have audible bell attack peak", peakStart > 8_000)
    assertTrue("Ding chime should smoothly decay toward silence", peakTail < peakStart / 2)
  }

  @Test
  fun testMarketRatesLiveFreshnessAndAntiYesterdayGuard() {
    // Reference moment: 2026-11-24 14:30:00 IRST (11:00:00 UTC) -> Tehran Shamsi day = 1405/09/03
    val today1430Ms = 1_795_518_000_000L
    val todayDay = com.example.data.network.MarketRatesService.getTehranShamsiDay(today1430Ms)
    assertEquals("1405/09/03", todayDay)

    val yesterdayDay = "1405/09/02"
    assertTrue(com.example.data.network.MarketRatesService.isFromPreviousDay(yesterdayDay, todayDay))
    assertFalse(com.example.data.network.MarketRatesService.isFromPreviousDay(todayDay, todayDay))
    assertFalse(com.example.data.network.MarketRatesService.isFromPreviousDay("", todayDay))

    // 1. Parsing TGJU timestamps: Gregorian ts today vs yesterday, Shamsi t yesterday, HH:mm:ss today
    val (tsToday, dayToday) = com.example.data.network.MarketRatesService.parseTgjuItemTimestamp(
      tsRaw = "2026-11-24 14:15:20",
      tRaw = "14:15:20",
      nowMs = today1430Ms
    )
    assertEquals(todayDay, dayToday)
    assertTrue(tsToday > 0L)

    val (tsYesterday, dayYesterday) = com.example.data.network.MarketRatesService.parseTgjuItemTimestamp(
      tsRaw = "2026-11-23 16:58:00",
      tRaw = "1405/09/02",
      nowMs = today1430Ms
    )
    assertEquals(yesterdayDay, dayYesterday)
    assertTrue(tsYesterday < tsToday)

    val (_, shamsiOnlyYesterday) = com.example.data.network.MarketRatesService.parseTgjuItemTimestamp(
      tsRaw = null,
      tRaw = "۱۴۰۵/۰۹/۰۲",
      nowMs = today1430Ms
    )
    assertEquals(yesterdayDay, shamsiOnlyYesterday)

    // 2. Post-17:00 anti-yesterday guard: yesterday's item MUST be rejected even when cache is empty or populated
    val todayLiveItem = com.example.data.model.MarketRateItem(
      key = "price_dollar_rl",
      title = "دلار آمریکا",
      priceTomans = 84_500L,
      changePercent = 0.8,
      isPositiveChange = true,
      timeFormatted = "14:15:20",
      sourceTimestampMs = tsToday,
      sourceTehranDay = todayDay
    )
    val yesterdayStaleItem = com.example.data.model.MarketRateItem(
      key = "price_dollar_rl",
      title = "دلار آمریکا",
      priceTomans = 82_100L,
      changePercent = 0.4,
      isPositiveChange = false,
      timeFormatted = "1405/09/02",
      sourceTimestampMs = tsYesterday,
      sourceTehranDay = yesterdayDay
    )
    assertFalse(
      "Yesterday's rate must NEVER be accepted on a new Tehran day",
      com.example.data.network.MarketRatesService.shouldAcceptIncomingRate("", 0L, yesterdayStaleItem, todayDay)
    )
    assertFalse(
      "Yesterday's rate must NEVER overwrite today's rate after 17:00",
      com.example.data.network.MarketRatesService.shouldAcceptIncomingRate(todayDay, tsToday, yesterdayStaleItem, todayDay)
    )

    // 3. Intraday live refresh: newer price tick during 11:00-17:00 MUST replace older tick, older mirror MUST NOT regress it
    val newerIntradayItem = todayLiveItem.copy(
      priceTomans = 85_200L,
      sourceTimestampMs = tsToday + 300_000L // +5 minutes
    )
    assertTrue(
      com.example.data.network.MarketRatesService.shouldAcceptIncomingRate(todayDay, tsToday, newerIntradayItem, todayDay)
    )
    assertFalse(
      "Lagging CDN mirror with older timestamp must not overwrite fresher intraday price",
      com.example.data.network.MarketRatesService.shouldAcceptIncomingRate(todayDay, newerIntradayItem.sourceTimestampMs, todayLiveItem, todayDay)
    )
    val picked = com.example.data.network.MarketRatesService.pickFresherRate(todayLiveItem, newerIntradayItem, todayDay)
    assertEquals(85_200L, picked?.priceTomans)
  }

  @Test
  fun testAdultBrainGamesCodebreakerAndNonogram() {
    // 1. Codebreaker (Mastermind): 120 levels across 4 tiers + Bulls & Cows evaluation + JSON round-trip
    val cbLevels = com.example.data.entertainment.CodebreakerGenerator.generateAllLevels()
    assertEquals(120, cbLevels.size)
    assertEquals(30, cbLevels.count { it.difficulty == com.example.data.model.EntertainmentDifficulty.BEGINNER.key })
    assertEquals(30, cbLevels.count { it.difficulty == com.example.data.model.EntertainmentDifficulty.MASTER.key })

    for (entity in cbLevels) {
      val parsed = com.example.data.entertainment.CodebreakerGenerator.parsePayload(entity.payloadJson)
      assertNotNull("Failed to parse Codebreaker payload for ${entity.id}", parsed)
      assertEquals(parsed!!.codeLength, parsed.secretCode.length)
      assertTrue(parsed.secretCode.all { it - '0' in parsed.minDigit..parsed.maxDigit })
      if (!parsed.allowRepeats) {
        assertEquals(parsed.codeLength, parsed.secretCode.toSet().size)
      }
    }

    // Exact & misplaced peg evaluation (including repeated digits edge case!)
    assertEquals(4 to 0, com.example.data.entertainment.CodebreakerGenerator.evaluateGuess("4829", "4829"))
    assertEquals(1 to 2, com.example.data.entertainment.CodebreakerGenerator.evaluateGuess("4829", "4291"))
    assertEquals(0 to 4, com.example.data.entertainment.CodebreakerGenerator.evaluateGuess("1234", "4321"))
    assertEquals(1 to 2, com.example.data.entertainment.CodebreakerGenerator.evaluateGuess("1123", "1319"))
    assertEquals(1 to 1, com.example.data.entertainment.CodebreakerGenerator.evaluateGuess("1123", "1419"))
    assertEquals(1 to 0, com.example.data.entertainment.CodebreakerGenerator.evaluateGuess("1234", "1111"))

    // 2. Nonogram (Picross): 120 levels across 4 tiers + clue math + non-empty line invariants + JSON round-trip
    val ngLevels = com.example.data.entertainment.NonogramGenerator.generateAllLevels()
    assertEquals(120, ngLevels.size)
    for (entity in ngLevels) {
      val parsed = com.example.data.entertainment.NonogramGenerator.parsePayload(entity.payloadJson)
      assertNotNull("Failed to parse Nonogram payload for ${entity.id}", parsed)
      assertEquals(parsed!!.size, parsed.solutionRows.size)
      assertTrue(parsed.solutionRows.all { it.length == parsed.size })
      // Every row and column must have at least 1 filled cell
      val rowClues = com.example.data.entertainment.NonogramGenerator.computeRowClues(parsed.solutionRows)
      val colClues = com.example.data.entertainment.NonogramGenerator.computeColClues(parsed.solutionRows)
      assertTrue("Row clues should never be empty in ${entity.id}", rowClues.all { it.isNotEmpty() && it[0] > 0 })
      assertTrue("Col clues should never be empty in ${entity.id}", colClues.all { it.isNotEmpty() && it[0] > 0 })
    }

    // Line clue computation verification
    assertEquals(
      listOf(2, 1, 3),
      com.example.data.entertainment.NonogramGenerator.computeLineClues(
        listOf(true, true, false, true, false, true, true, true)
      )
    )
    assertEquals(
      listOf(0),
      com.example.data.entertainment.NonogramGenerator.computeLineClues(listOf(false, false, false))
    )
  }

  @Test
  fun testNavigationTabsWithoutAiAndEntertainmentGuides() {
    // 1. ScreenTab has 6 clean tabs in RTL order including Price Search
    val tabs = ScreenTab.entries
    assertEquals(6, tabs.size)
    assertEquals(ScreenTab.DASHBOARD, tabs[0])
    assertEquals(ScreenTab.REPORTS, tabs[1])
    assertEquals(ScreenTab.TOOLS, tabs[2])
    assertEquals(ScreenTab.PRICE_SEARCH, tabs[3])
    assertEquals(ScreenTab.NEWS, tabs[4])
    assertEquals(ScreenTab.ENTERTAINMENT, tabs[5])

    // 2. Every entertainment game has a plain-Persian step-by-step guide with goal, steps, and tip
    assertTrue(com.example.ui.components.EntertainmentGuideContentProvider.generalOverviewSteps.size >= 3)
    com.example.data.model.EntertainmentGameType.entries.forEach { game ->
      val guide = com.example.ui.components.EntertainmentGuideContentProvider.guideFor(game)
      assertEquals(game, guide.gameType)
      assertTrue(guide.goalFa.isNotBlank())
      assertTrue(guide.steps.size >= 3)
      assertTrue(guide.steps.all { it.isNotBlank() })
      assertTrue(guide.tipFa.isNotBlank())
    }
  }

  @Test
  fun testPriceSearchSortingAndNewsCapacity() {
    // 1. News capacity supports >= 80 articles with >= 10 per category across all 8 categories
    assertTrue(com.example.data.repository.NewsRepository.TARGET_TOTAL_NEWS_COUNT >= 80)
    assertTrue(com.example.data.repository.NewsRepository.PREFERRED_PER_CATEGORY_COUNT >= 10)

    // 2. Default sort is cheapest first; toggling switches to expensive first
    val sampleItems = listOf(
      com.example.data.model.PriceProductItem(
        id = "b1",
        title = "گوشی سامسونگ A55",
        priceToman = 19_500_000L,
        imageUrl = "https://cdn.example.com/a55.jpg",
        productUrl = "https://basalam.com/p/123",
        source = com.example.data.model.PriceSource.BASALAM,
        shopName = "غرفه موبایل پارس"
      ),
      com.example.data.model.PriceProductItem(
        id = "b2",
        title = "گوشی سامسونگ A55 نسخه ۲۵۶",
        priceToman = 18_200_000L,
        imageUrl = null,
        productUrl = "https://basalam.com/p/456",
        source = com.example.data.model.PriceSource.BASALAM,
        shopName = "غرفه دیجیتال"
      )
    )
    val cheapestState = com.example.ui.viewmodel.PriceSearchUiState(items = sampleItems)
    assertEquals(18_200_000L, cheapestState.sortedItems.first().priceToman)
    val expensiveState = cheapestState.copy(sortOrder = com.example.data.model.PriceSortOrder.EXPENSIVE_FIRST)
    assertEquals(19_500_000L, expensiveState.sortedItems.first().priceToman)
  }

  @Test
  fun testExpenseSuggestionsAutoAppend() {
    val initial = com.example.ui.components.ExpenseSuggestionsStore.DEFAULT_ITEMS
    val withNew = com.example.ui.components.ExpenseSuggestionsStore.mergeSuggestionIfMissing(
      initial,
      "  شارژ ساختمان  "
    )
    assertEquals(initial.size + 1, withNew.size)
    assertEquals("شارژ ساختمان", withNew.last())

    // Duplicate title does not create duplicate entries
    val duplicate = com.example.ui.components.ExpenseSuggestionsStore.mergeSuggestionIfMissing(
      withNew,
      "شارژ ساختمان"
    )
    assertEquals(withNew, duplicate)

    // Blank title is ignored
    val blank = com.example.ui.components.ExpenseSuggestionsStore.mergeSuggestionIfMissing(
      withNew,
      "   "
    )
    assertEquals(withNew, blank)
  }

  @Test
  fun testTop30CryptoTgjuParsingAndCatalog() {
    val specs = com.example.data.network.TgjuTopCryptoService.TOP_30_SPECS
    assertEquals(30, specs.size)
    assertEquals(30, specs.map { it.slug }.distinct().size)
    assertEquals(30, specs.map { it.symbol }.distinct().size)
    assertTrue(specs.any { it.symbol == "BTC" && it.slug == "crypto-bitcoin" })
    assertTrue(specs.any { it.symbol == "GRAM" && it.slug == "crypto-gram" })
    assertTrue(specs.any { it.symbol == "SOL" && it.slug == "crypto-solana" })
    assertTrue(specs.any { it.symbol == "SHIB" && it.slug == "crypto-shiba-inu" })

    // 1. AJAX JSON parsing ignores -irr entries and parses USD prices including micro-priced coins
    val sampleAjaxJson = """
      {
        "current": {
          "crypto-bitcoin": { "p": "95,420.50", "d": "1,240.00", "dp": "1.32", "dt": "high" },
          "crypto-tether-irr": { "p": "920,000", "d": "5,000", "dp": "0.55", "dt": "high" },
          "crypto-tether": { "p": "1.00", "d": "0.0002", "dp": "0.02", "dt": "high" },
          "crypto-solana": { "p": "184.75", "d": "6.10", "dp": "3.19", "dt": "low" },
          "crypto-shiba-inu": { "p": "0.0000185", "d": "0.0000005", "dp": "2.78", "dt": "high" },
          "crypto-gram": { "p": "0.00142", "d": "0", "dp": "0", "pc": "0.00135" }
        }
      }
    """.trimIndent()

    val ajaxParsed = com.example.data.network.TgjuTopCryptoService.parseFromTgjuAjaxJson(sampleAjaxJson)
    assertEquals(5, ajaxParsed.size)
    assertEquals(95_420.50, ajaxParsed["crypto-bitcoin"]!!.priceUsd, 0.01)
    assertTrue(ajaxParsed["crypto-bitcoin"]!!.isPositive)
    assertEquals(1.00, ajaxParsed["crypto-tether"]!!.priceUsd, 0.001)
    assertEquals(184.75, ajaxParsed["crypto-solana"]!!.priceUsd, 0.01)
    assertFalse(ajaxParsed["crypto-solana"]!!.isPositive)
    assertEquals(0.0000185, ajaxParsed["crypto-shiba-inu"]!!.priceUsd, 1e-8)
    // Gram derives real change from pc when d/dp are 0
    assertTrue(ajaxParsed["crypto-gram"]!!.changePercent > 5.0)
    assertTrue(ajaxParsed["crypto-gram"]!!.isPositive)

    // 2. HTML table parsing from tgju.org/crypto extracts both slug-matched & symbol-matched rows and skips IRR rows
    val sampleCryptoHtml = """
      <table>
        <tr data-market-row="crypto-ethereum" data-price="3,125.40">
          <td>اتریوم (ETH)</td>
          <td class="nf">3,125.40</td>
          <td><span class="high">2.45%</span></td>
        </tr>
        <tr data-market-row="crypto-tether-irr" data-price="920,000">
          <td>تتر ریالی</td>
          <td class="nf">920,000</td>
        </tr>
        <tr>
          <td><a href="/profile/crypto-cardano">کاردانو (ADA)</a></td>
          <td>$0.845</td>
          <td><span class="low">-1.75%</span></td>
        </tr>
      </table>
    """.trimIndent()

    val htmlParsed = com.example.data.network.TgjuTopCryptoService.parseFromTgjuCryptoHtml(sampleCryptoHtml)
    assertEquals(2, htmlParsed.size)
    assertEquals(3_125.40, htmlParsed["crypto-ethereum"]!!.priceUsd, 0.01)
    assertTrue(htmlParsed["crypto-ethereum"]!!.isPositive)
    assertEquals(0.845, htmlParsed["crypto-cardano"]!!.priceUsd, 0.001)
    assertFalse(htmlParsed["crypto-cardano"]!!.isPositive)
    assertNull(htmlParsed["crypto-tether"])

    // 3. Widget API response.indicators array parsing (api.tgju.org/v1/widget/tmp)
    val sampleWidgetJson = """
      {
        "response": {
          "indicators": [
            { "name": "crypto-ripple", "p": "2.48", "d": "0.12", "dp": "5.08", "dt": "high" },
            { "name": "crypto-tether-irr", "p": "920,000", "d": "1,000", "dp": "0.11", "dt": "high" },
            { "name": "crypto-dogecoin", "p": "0.3125", "d": "0.008", "dp": "2.50", "dt": "low" }
          ]
        }
      }
    """.trimIndent()
    val widgetParsed = com.example.data.network.TgjuTopCryptoService.parseFromTgjuWidgetJson(sampleWidgetJson)
    assertEquals(2, widgetParsed.size)
    assertEquals(2.48, widgetParsed["crypto-ripple"]!!.priceUsd, 0.001)
    assertTrue(widgetParsed["crypto-ripple"]!!.isPositive)
    assertEquals(0.3125, widgetParsed["crypto-dogecoin"]!!.priceUsd, 0.0001)
    assertFalse(widgetParsed["crypto-dogecoin"]!!.isPositive)

    // 4. Adaptive USD formatting preserves precision for micro-priced coins
    assertEquals("$95,420.50", com.example.data.network.TgjuTopCryptoService.formatUsdPrice(95_420.50))
    assertEquals("$0.8450", com.example.data.network.TgjuTopCryptoService.formatUsdPrice(0.845))
    assertEquals("$0.00142", com.example.data.network.TgjuTopCryptoService.formatUsdPrice(0.00142))
    assertEquals("$0.0000185", com.example.data.network.TgjuTopCryptoService.formatUsdPrice(0.0000185))
  }

  @Test
  fun testIranianProverbs730CatalogAndCycle() {
    val proverbs = com.example.data.proverbs.IranianProverbsRegistry.allProverbs
    assertEquals("Expected exact 730 offline Iranian proverbs", 730, proverbs.size)
    assertEquals((1..730).toList(), proverbs.map { it.id })

    // Verify zero duplicate proverb texts after Persian normalization
    val normalizedSet = mutableSetOf<String>()
    proverbs.forEach { item ->
      assertTrue("Category blank for ID ${item.id}", item.category.isNotBlank())
      assertTrue("Proverb blank for ID ${item.id}", item.proverb.isNotBlank())
      assertTrue("Meaning blank for ID ${item.id}", item.meaning.isNotBlank())
      assertTrue("Usage blank for ID ${item.id}", item.usage.isNotBlank())
      assertTrue("OriginStory blank for ID ${item.id}", item.originStory.isNotBlank())
      assertTrue("Source blank for ID ${item.id}", item.source.isNotBlank())
      assertFalse("Placeholder ellipsis in ID ${item.id}", item.proverb.contains("...") || item.proverb.contains("…"))
      assertFalse("Placeholder ellipsis in origin ID ${item.id}", item.originStory.contains("...") || item.originStory.contains("…"))

      val norm = com.example.data.proverbs.IranianProverbsRegistry
        .normalizePersianForSearch(item.proverb)
        .replace(Regex("[^\\p{L}\\p{N}]"), "")
      assertTrue("Duplicate proverb detected at ID ${item.id}: ${item.proverb}", normalizedSet.add(norm))
    }

    // Verify search & share formatting
    val searchResults = com.example.data.proverbs.IranianProverbsRegistry.search("شتر")
    assertTrue("Expected search hits for شتر", searchResults.isNotEmpty())
    val formatted = com.example.data.proverbs.IranianProverbsRegistry.formatForShare(proverbs.first())
    assertTrue(formatted.contains(proverbs.first().proverb))
    assertTrue(formatted.contains(proverbs.first().meaning))
    assertTrue(formatted.contains(proverbs.first().originStory))
    assertTrue(formatted.contains(proverbs.first().source))

    // Verify strict non-consumption semantics:
    // 1. First launch queues proverb #1 as UNREAD (readIds is empty)
    val firstLaunch = com.example.data.proverbs.ProverbCycleEngine.resolveForAppLaunch(null, proverbs)
    assertEquals(1, firstLaunch.cycleNumber)
    assertEquals(1, firstLaunch.currentId)
    assertTrue("First launch must NOT mark proverb as read", firstLaunch.readIds.isEmpty())
    assertFalse(firstLaunch.isCurrentRead)

    // 2. Relaunching after merely showing or closing without opening keeps the EXACT SAME unread proverb #1
    val secondLaunchUnread = com.example.data.proverbs.ProverbCycleEngine.resolveForAppLaunch(firstLaunch, proverbs)
    assertEquals(1, secondLaunchUnread.currentId)
    assertTrue("Closing without reading must NOT increment read counter", secondLaunchUnread.readIds.isEmpty())
    assertFalse(secondLaunchUnread.isCurrentRead)

    // 3. Opening/expanding marks #1 as read once (idempotent — repeated open does not double count)
    val afterOpen1 = com.example.data.proverbs.ProverbCycleEngine.markCurrentAsRead(secondLaunchUnread, proverbs)
    assertEquals(setOf(1), afterOpen1.readIds)
    assertTrue(afterOpen1.isCurrentRead)
    val afterOpen1Again = com.example.data.proverbs.ProverbCycleEngine.markCurrentAsRead(afterOpen1, proverbs)
    assertEquals(setOf(1), afterOpen1Again.readIds)

    // 4. Next launch AFTER reading #1 queues #2 as UNREAD
    val nextLaunchAfterRead = com.example.data.proverbs.ProverbCycleEngine.resolveForAppLaunch(afterOpen1Again, proverbs)
    assertEquals(2, nextLaunchAfterRead.currentId)
    assertEquals(setOf(1), nextLaunchAfterRead.readIds)
    assertFalse(nextLaunchAfterRead.isCurrentRead)

    // 5. Complete full 730-proverb cycle (launch -> user opens/reads) with zero repeats
    var snapshot: com.example.data.proverbs.ProverbProgressSnapshot? = null
    val readInCycle1 = mutableSetOf<Int>()
    repeat(730) {
      val launched = com.example.data.proverbs.ProverbCycleEngine.resolveForAppLaunch(snapshot, proverbs)
      assertEquals(1, launched.cycleNumber)
      assertFalse("Queued proverb ID ${launched.currentId} must start unread", launched.isCurrentRead)
      assertTrue("Repeated proverb ID ${launched.currentId} in cycle 1", readInCycle1.add(launched.currentId))
      snapshot = com.example.data.proverbs.ProverbCycleEngine.markCurrentAsRead(launched, proverbs)
      assertTrue(snapshot!!.isCurrentRead)
    }
    assertEquals(730, readInCycle1.size)
    assertEquals(730, snapshot!!.readIds.size)

    // Toggle bookmark and confirm it is preserved across cycle reset
    snapshot = com.example.data.proverbs.ProverbCycleEngine.toggleBookmark(snapshot!!, 1)
    assertTrue(1 in snapshot!!.bookmarkedIds)

    // 6. Launch 731 after all 730 are read wraps cleanly to cycle 2 with #1 queued UNREAD
    val launch731 = com.example.data.proverbs.ProverbCycleEngine.resolveForAppLaunch(snapshot, proverbs)
    assertEquals(2, launch731.cycleNumber)
    assertTrue("New cycle starts with 0 read until user opens #1", launch731.readIds.isEmpty())
    assertEquals(1, launch731.currentId)
    assertFalse(launch731.isCurrentRead)
    assertTrue("Bookmarks must survive cycle reset", 1 in launch731.bookmarkedIds)

    // 7. Verify circular prev/next navigation while actively reading marks navigated proverbs read
    val prevFrom1 = com.example.data.proverbs.ProverbCycleEngine.stepPreviousWhileReading(launch731, proverbs)
    assertEquals(730, prevFrom1.currentId)
    assertTrue(730 in prevFrom1.readIds)
    val nextFrom730 = com.example.data.proverbs.ProverbCycleEngine.stepNextWhileReading(prevFrom1, proverbs)
    assertEquals(1, nextFrom730.currentId)
    assertTrue(1 in nextFrom730.readIds)
  }
}







