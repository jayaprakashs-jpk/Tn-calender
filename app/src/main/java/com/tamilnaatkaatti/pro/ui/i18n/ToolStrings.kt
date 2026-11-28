package com.tamilnaatkaatti.pro.ui.i18n

import com.tamilnaatkaatti.pro.engine.panchangam.Label

private fun t(ta: String, en: String) = Label(ta, en)

/** Strings for the Phase 3 tools. */
object TS {
    val tools = t("கருவிகள்", "Tools")
    val save = t("சேமி", "Save")
    val delete = t("நீக்கு", "Delete")
    val edit = t("திருத்து", "Edit")
    val add = t("சேர்", "Add")
    val close = t("மூடு", "Close")
    val confirmDelete = t("நிச்சயமாக நீக்கவா?", "Delete this for sure?")
    val required = t("இது தேவை", "This is needed")
    val badAmount = t("சரியான தொகை இல்லை", "Not a valid amount")
    val date = t("தேதி", "Date")
    val notes = t("குறிப்பு", "Notes")
    val total = t("மொத்தம்", "Total")
    val empty = t("இன்னும் எதுவும் இல்லை. + அழுத்திச் சேர்க்கவும்.", "Nothing here yet. Tap + to add.")
    val exportCsv = t("CSV ஏற்றுமதி", "Export CSV")
    val exportPdf = t("PDF ஏற்றுமதி", "Export PDF")
    val exported = t("சேமிக்கப்பட்டது", "Saved")
    val failed = t("தோல்வி", "Failed")
    val search = t("பெயர் / ஊர் தேடு", "Search name or village")

    // Moi
    val moi = t("மொய் கணக்கு", "Moi Ledger")
    val moiSub = t("விழா வாரியாக மொய் வரவு, செலவு", "Moi received and given, by function")
    val newFunction = t("புதிய விழா", "New function")
    val functionName = t("விழா பெயர்", "Function name")
    val place = t("இடம்", "Place")
    val personName = t("பெயர்", "Name")
    val village = t("ஊர்", "Village")
    val amount = t("தொகை (₹)", "Amount (₹)")
    val received = t("வரவு", "Received")
    val given = t("செலவு (நாம் செய்தது)", "Given (by us)")
    val entries = t("பதிவுகள்", "entries")
    val net = t("நிகர", "Net")

    // Chit
    val chit = t("சீட்டு கணக்கு", "Chit Fund")
    val chitSub = t("மாதத் தவணை, ஏலம், ஈவுத்தொகை", "Monthly due, auction and dividend")
    val newChit = t("புதிய சீட்டு", "New chit")
    val chitName = t("சீட்டு பெயர்", "Chit name")
    val organizer = t("நடத்துபவர்", "Organizer")
    val chitValue = t("சீட்டுத் தொகை (₹)", "Chit value (₹)")
    val members = t("உறுப்பினர்கள்", "Members")
    val months = t("மாதங்கள்", "Months")
    val monthlyDue = t("மாதத் தவணை (₹)", "Monthly due (₹)")
    val commission = t("கமிஷன் %", "Commission %")
    val startDate = t("தொடக்க தேதி", "Start date")
    val month = t("மாதம்", "Month")
    val auctionDiscount = t("ஏலக் கழிவு (₹)", "Auction discount (₹)")
    val dividend = t("ஈவுத்தொகை", "Dividend")
    val payable = t("செலுத்த வேண்டியது", "Payable")
    val prize = t("ஏலம் எடுத்தவருக்கு", "Prize to winner")
    val paid = t("செலுத்தியது", "Paid")
    val notPaid = t("செலுத்தவில்லை", "Not paid")
    val wonByMe = t("நான் ஏலம் எடுத்தேன்", "I took this auction")
    val paidSoFar = t("இதுவரை செலுத்தியது", "Paid so far")
    val dividendSoFar = t("இதுவரை ஈவுத்தொகை", "Dividend so far")
    val monthsPaid = t("செலுத்திய மாதங்கள்", "Months paid")
    val chitHelp = t(
        "ஏலக் கழிவில் கமிஷன் போக மீதி அனைவருக்கும் சமமாகப் பிரிக்கப்படும். அதுவே ஈவுத்தொகை.",
        "The auction discount minus the commission is shared equally by all members. That share is the dividend."
    )

    // Invoice
    val invoice = t("பில் / இன்வாய்ஸ்", "Invoice")
    val invoiceSub = t("பொருட்கள், மொத்தம், PDF", "Items, totals and PDF")
    val newInvoice = t("புதிய பில்", "New invoice")
    val invoiceNo = t("பில் எண்", "Invoice no.")
    val customer = t("வாடிக்கையாளர்", "Customer")
    val phone = t("தொலைபேசி", "Phone")
    val address = t("முகவரி", "Address")
    val item = t("பொருள்", "Item")
    val qty = t("அளவு", "Qty")
    val rate = t("விலை (₹)", "Rate (₹)")
    val addItem = t("பொருள் சேர்", "Add item")
    val taxPercent = t("வரி %", "Tax %")
    val discount = t("தள்ளுபடி (₹)", "Discount (₹)")
    val subtotal = t("கூட்டுத்தொகை", "Subtotal")
    val tax = t("வரி", "Tax")
    val sharePdf = t("PDF பகிர்", "Share PDF")
    val businessName = t("கடை / நிறுவனப் பெயர்", "Shop or business name")

    // Age
    val age = t("வயது கணிப்பான்", "Age Calculator")
    val ageSub = t("வயது மற்றும் இருவர் வயது வித்தியாசம்", "Age, and the age gap between two people")
    val birthDate = t("பிறந்த தேதி", "Date of birth")
    val onDate = t("இந்த தேதியில்", "On this date")
    val years = t("வருடம்", "years")
    val monthsWord = t("மாதம்", "months")
    val days = t("நாள்", "days")
    val totalDays = t("மொத்த நாட்கள்", "Total days")
    val totalWeeks = t("மொத்த வாரங்கள்", "Total weeks")
    val totalMonths = t("மொத்த மாதங்கள்", "Total months")
    val nextBirthday = t("அடுத்த பிறந்தநாள்", "Next birthday")
    val daysLeft = t("நாட்கள் உள்ளன", "days to go")
    val bornOn = t("பிறந்த கிழமை", "Born on")
    val difference = t("வயது வித்தியாசம்", "Age difference")
    val personA = t("முதல் நபர்", "Person A")
    val personB = t("இரண்டாம் நபர்", "Person B")
    val olderA = t("முதல் நபர் மூத்தவர்", "Person A is older")
    val olderB = t("இரண்டாம் நபர் மூத்தவர்", "Person B is older")
    val sameDay = t("ஒரே நாளில் பிறந்தவர்கள்", "Born on the same day")

    // Expiry
    val expiry = t("காலாவதி மேலாளர்", "Expiry Manager")
    val expirySub = t("மருந்து, ஆவணம், மளிகை காலாவதி நினைவூட்டல்", "Reminders for medicines, documents, groceries")
    val newItem = t("புதிய பொருள்", "New item")
    val itemName = t("பொருள் பெயர்", "Item name")
    val category = t("வகை", "Category")
    val expiryDate = t("காலாவதி தேதி", "Expiry date")
    val remindBefore = t("எத்தனை நாள் முன் நினைவூட்ட", "Remind how many days before")
    val medicine = t("மருந்து", "Medicine")
    val document = t("ஆவணம்", "Document")
    val grocery = t("மளிகை", "Grocery")
    val other = t("மற்றவை", "Other")
    val expired = t("காலாவதியானது", "Expired")
    val expiresToday = t("இன்று காலாவதி", "Expires today")
    val daysToExpiry = t("நாளில் காலாவதி", "days left")
    val expiryAlerts = t("காலாவதி அறிவிப்பு (தினமும் காலை 9)", "Expiry alerts (daily, about 9 AM)")

    // Water
    val water = t("தண்ணீர் நினைவூட்டல்", "Water Reminder")
    val waterSub = t("தினசரி இலக்கு, இடைவெளி அறிவிப்பு", "Daily goal and interval reminders")
    val today = t("இன்று", "Today")
    val goal = t("இலக்கு (மி.லி.)", "Goal (ml)")
    val interval = t("இடைவெளி (நிமிடம்)", "Interval (minutes)")
    val fromHour = t("தொடங்கும் நேரம்", "Start hour")
    val toHour = t("முடியும் நேரம்", "End hour")
    val remindMe = t("நினைவூட்டு", "Remind me")
    val ml = t("மி.லி.", "ml")
    val waterNote = t(
        "Android 15 நிமிடத்திற்குக் குறைவான இடைவெளியை அனுமதிப்பதில்லை. பேட்டரி சேமிப்பில் சில நிமிடம் தாமதமாகலாம்.",
        "Android does not allow less than 15 minutes between reminders. Battery saver may delay them a little."
    )

    // Notes
    val notesTitle = t("குறிப்புகள் & செய்ய வேண்டியவை", "Notes & To-Do")
    val notesSub = t("நாட்காட்டி தேதியுடன் இணைந்த குறிப்புகள்", "Notes tied to calendar dates")
    val newNote = t("புதிய குறிப்பு", "New note")
    val title = t("தலைப்பு", "Title")
    val details = t("விவரம்", "Details")
    val isTodo = t("செய்ய வேண்டியது (To-Do)", "This is a to-do")
    val reminder = t("நினைவூட்டல் நேரம்", "Reminder time")
    val noReminder = t("நினைவூட்டல் இல்லை", "No reminder")
    val setReminder = t("நினைவூட்டல் அமை", "Set reminder")
    val clearReminder = t("நினைவூட்டல் நீக்கு", "Clear reminder")
    val notesForDay = t("இந்த நாளின் குறிப்புகள்", "Notes for this day")
    val allNotes = t("அனைத்து குறிப்புகள்", "All notes")
    val openNotes = t("குறிப்புகளைத் திற", "Open notes")

    // Sounds
    val sounds = t("பக்தி ஒலி", "Devotional Sounds")
    val soundsSub = t("கோயில் மணி, ஓம் நாதம்", "Temple bell and Om chant")
    val bell = t("கோயில் மணி", "Temple bell")
    val om = t("ஓம் நாதம்", "Om chant")
    val play = t("ஒலிக்கவும்", "Play")
    val stop = t("நிறுத்து", "Stop")
    val repeat = t("எத்தனை முறை", "Times")
    val nowPlaying = t("ஒலிக்கிறது", "Playing")
    val soundNote = t(
        "இந்த ஒலிகள் செயலிக்குள்ளேயே கணித முறையில் உருவாக்கப்படுகின்றன. ஒலிக் கோப்புகள் இல்லை.",
        "These sounds are made inside the app with maths. There are no audio files."
    )

    // Backup
    val backup = t("காப்பு & மீட்பு", "Backup & Restore")
    val backupSub = t("அனைத்து தரவையும் JSON கோப்பாக", "All your data as one JSON file")
    val makeBackup = t("காப்புக் கோப்பு உருவாக்கு", "Create backup file")
    val restoreBackup = t("காப்புக் கோப்பிலிருந்து மீட்டெடு", "Restore from backup file")
    val restoreWarning = t(
        "இப்போது உள்ள அனைத்து மொய், சீட்டு, பில், குறிப்பு, காலாவதி, தண்ணீர் பதிவுகளும் நீக்கப்பட்டு இந்தக் கோப்பின் தரவு வைக்கப்படும்.",
        "All current Moi, Chit, Invoice, Notes, Expiry and Water data will be replaced with the data in this file."
    )
    val records = t("பதிவுகள்", "records")
    val restoreDone = t("மீட்டெடுக்கப்பட்டது", "Restored")
    val backupDone = t("காப்பு சேமிக்கப்பட்டது", "Backup saved")
    val backupHelp = t(
        "கோப்பு உங்கள் போனில் நீங்கள் தேர்ந்தெடுக்கும் இடத்தில் சேமிக்கப்படும். Google Drive-க்கு நீங்களே நகலெடுக்கலாம். செயலி எதையும் இணையத்திற்கு அனுப்பாது.",
        "The file is saved where you choose on your phone. You can copy it to Google Drive yourself. The app never sends anything online."
    )
    val backupFileFrom = t("கோப்பு உருவான நாள்", "File made on")
}
