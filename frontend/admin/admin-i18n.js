/* Filipino copy for the station console. Loaded before js/language.js. */
(function () {
  "use strict";

  var MAP = {
    // Window, rail and tabs
    "Center GO — Barangay Health Portal": "Center GO — Portal Pangkalusugan ng Barangay",
    "Center GO · Barangay Health Portal": "Center GO · Portal Pangkalusugan ng Barangay",
    "Barangay Health Portal": "Portal Pangkalusugan ng Barangay",
    "Center GO Overview": "Pangkalahatang Tanaw ng Center GO",
    "Medicine inventory": "Imbentaryo ng Gamot",
    "Overview": "Pangkalahatan",
    "Inventory": "Imbentaryo",
    "Programs": "Mga Programa",
    "Accounts": "Mga Akawnt",
    "Archive": "Sinupan",
    "Appearance": "Hitsura",
    "Medicine list": "Listahan ng gamot",
    "Public site": "Pampublikong site",
    "Hide names": "Itago ang pangalan",
    "Show names": "Ipakita ang pangalan",
    "Collapse sidebar": "Itupi ang gilid na menu",
    "Expand sidebar": "Palawakin ang gilid na menu",
    "Show sidebar names": "Ipakita ang mga pangalan sa gilid",
    "Console sections": "Mga bahagi ng console",
    "Views": "Mga pahina",
    "Database…": "Database…",
    "Sign out": "Mag-sign out",
    "Home": "Tahanan",
    "Close": "Isara",

    // Search, filters & tooltips
    "Search code, name or category…": "Maghanap ng kodigo, pangalan, o kategorya…",
    "Search the shelves": "Maghanap sa mga estante",
    "Filter the shelves": "Salain ang mga estante",
    "Select every medicine shown": "Piliin ang lahat ng gamot na nakikita",
    "Search a title or date…": "Maghanap ng pamagat o petsa…",
    "Search the announcements": "Maghanap sa mga anunsyo",
    "Filter announcements by station": "Salain ang mga anunsyo ayon sa istasyon",
    "Filter the announcements": "Salain ang mga anunsyo",
    "Search the accounts": "Maghanap sa mga akawnt",
    "Search a name, username, barangay or role…": "Maghanap ng pangalan, pangalan ng user, barangay, o tungkulin…",
    "Units per selected medicine": "Bilang ng yunit sa bawat napiling gamot",
    "Console preset": "Tema ng console",
    "MySQL status": "Kalagayan ng MySQL",
    "e.g. rhea.nurse": "hal. rhea.nurse",
    "Enter your password": "Ilagay ang iyong kontrasenyas",
    "Residents served": "Mga residenteng napaglingkuran",
    "One or two lines for the card.": "Isa o dalawang linya para sa kard.",
    "The full text.": "Ang buong teksto.",

    // Sign-in gate
    "We've kept": "Pinanatili naming malusog ang",
    "25 barangays": "25 barangay",
    "healthy – let's get back to care": "– ipagpatuloy natin ang pag-aalaga",
    "Your shift starts here 🚀": "Dito nagsisimula ang iyong tungkulin 🚀",
    "Center GO keeps the shelf, the bulletin and the station accounts in one place. Every account is issued by the main administrator — sign in to pick up where your barangay left off.":
      "Pinagsasama ng Center GO ang estante ng gamot, mga anunsyo, at mga akawnt ng istasyon sa isang lugar. Ang bawat akawnt ay ibinibigay ng punong tagapamahala — mag-sign in upang ipagpatuloy ang gawain ng inyong barangay.",
    "Welcome": "Maligayang Pagdating",
    "A brand new day at the station. Sign in and get started on your barangay's work.":
      "Panibagong araw sa istasyon. Mag-sign in at simulan ang gawain ng inyong barangay.",
    "Checking the database…": "Sinusuri ang database…",
    "Username": "Pangalan ng user",
    "Password": "Kontrasenyas",
    "Please complete this required field.": "Pakisagutan ang kinakailangang patlang na ito.",
    "Sign in": "Mag-sign in",
    "Show password": "Ipakita ang kontrasenyas",
    "Hide password": "Itago ang kontrasenyas",
    "That username and password do not match a station account.":
      "Walang akawnt ng istasyon na tugma sa pangalan ng user at kontrasenyas na iyon.",
    "That account is switched off. Ask the main admin.":
      "Nakapatay ang akawnt na iyon. Makipag-ugnayan sa punong tagapamahala.",
    "Sign in to use the console.": "Mag-sign in upang magamit ang console.",
    "Checking the station directory…": "Sinusuri ang talaan ng mga istasyon…",
    "That session has ended.": "Natapos na ang sesyon na iyon.",
    "That session has ended — sign in again.": "Natapos na ang sesyon na iyon — mag-sign in muli.",
    "Signed out of this browser.": "Naka-sign out ka na sa browser na ito.",
    "Your password changed — sign in again.": "Nabago ang iyong kontrasenyas — mag-sign in muli.",

    // Overview
    "Connecting…": "Kumokonekta…",
    "Connected": "Konektado",
    "Disconnected": "Hindi konektado",
    "Restock priority": "Prayoridad sa pagdagdag ng stock",
    "By category": "Ayon sa kategorya",
    "Medicines tracked": "Mga gamot na sinusubaybayan",
    "Below reorder level": "Mababa sa antas ng reorder",
    "Out of stock": "Ubos na ang stock",
    "Units on hand": "Yunit na hawak",
    "Out at 1+ stations": "Ubos sa 1+ istasyon",
    "Station-wide / other station": "Buong bayan / ibang istasyon",
    "Every shelf is above its reorder level.": "Lahat ng estante ay mataas sa antas ng reorder.",
    "The shelves are empty.": "Walang laman ang mga estante.",
    "tracked ·": "sinusubaybayan ·",
    "below reorder ·": "mababa sa reorder ·",
    "out ·": "ubos na ·",
    "announcements ·": "anunsyo ·",
    "featured": "tampok",

    // Table headers & common labels
    "Code": "Kodigo",
    "Medicine": "Gamot",
    "Category": "Kategorya",
    "On hand": "Nasa estante",
    "Expiry": "Pag-expire",
    "Status": "Kalagayan",
    "Counter": "Aksyon",
    "Date": "Petsa",
    "Announcement": "Anunsyo",
    "Station": "Istasyon",
    "Update": "Baguhin",
    "Name": "Pangalan",
    "Role": "Tungkulin",
    "Barangay": "Barangay",
    "Created": "Nilikha",
    "Manage": "Pamahalaan",
    "When": "Kailan",
    "Who": "Sino",
    "Action": "Gawain",
    "Account": "Akawnt",
    "Detail": "Detalye",
    "Form": "Anyo",
    "Unit": "Yunit",
    "Units": "Bilang ng yunit",
    "Reorder at": "Antas ng reorder",
    "Title": "Pamagat",
    "Metric value": "Halaga ng sukatan",
    "Metric label": "Label ng sukatan",
    "Excerpt": "Buod",
    "Body": "Buong teksto",
    "Full name": "Buong pangalan",
    "Barangay station": "Istasyon ng barangay",

    // Inventory
    "All barangays": "Lahat ng barangay",
    "All": "Lahat",
    "In stock": "May stock",
    "Low stock": "Mababa ang stock",
    "Expiring soon": "Malapit nang mag-expire",
    "0 selected": "0 ang napili",
    "Restock": "Magdagdag ng stock",
    "Dispense": "Mamahagi",
    "Clear": "Alisin ang pili",
    "Add medicine": "Magdagdag ng gamot",
    "No medicine matches that view.": "Walang gamot na tugma sa napiling salaan.",
    "Recent movements": "Mga huling galaw ng imbentaryo",
    "Nothing has moved yet — restock or dispense a line and it shows up here.":
      "Wala pang naitalang galaw — magdagdag ng stock o mamahagi ng gamot upang lumabas ito rito.",
    "Restocked": "Nagdagdag ng stock",
    "Dispensed": "Namahagi",
    "Pick a barangay station first": "Pumili muna ng istasyon ng barangay",
    "Pick a barangay station first.": "Pumili muna ng istasyon ng barangay.",
    "Pick a barangay station first — each station keeps its own count.":
      "Pumili muna ng istasyon ng barangay — bawat istasyon ay may sariling bilang.",
    "across 25 stations": "sa 25 istasyon",
    "here": "dito",
    "expired": "lipas na",
    "just now": "ngayon lang",
    "Reading the shelf…": "Binabasa ang estante…",
    "All barangays (station-wide)": "Lahat ng barangay (buong bayan)",
    "All stations": "Lahat ng istasyon",
    "Station-wide only": "Buong bayan lamang",
    "Confirm": "Kumpirmahin",
    "Remove from shelf": "Alisin sa estante",
    "How many units left the shelf?": "Ilang yunit ang lumabas sa estante?",
    "Cancel": "Kanselahin",
    "Save": "I-save",
    "Save changes": "I-save ang mga pagbabago",
    "A new line shows up in the overview's counts and restock order as soon as it is saved.":
      "Agad na lalabas ang bagong gamot sa mga bilang at prayoridad ng pangkalahatang tanaw kapag na-save.",
    "Only the details are replaced — the code and every station's count stay as they are.":
      "Mga detalye lamang ang papalitan — mananatili ang kodigo at ang bilang ng bawat istasyon.",
    "A new line opens with its count at Barangay I, the main station. Pick a station first to open it somewhere else.":
      "Magsisimula ang bilang ng bagong gamot sa Barangay I, ang punong istasyon. Pumili muna ng istasyon kung sa ibang barangay ito ilalagay.",
    "On hand across 25 stations": "Nasa estante sa 25 istasyon",
    "On hand at Barangay I (main)": "Nasa estante sa Barangay I (punong istasyon)",
    "A shelf line needs both a name and a category.": "Kailangang may pangalan at kategorya ang gamot.",
    "Enter how many units first.": "Ilagay muna ang bilang ng yunit.",
    "An announcement needs a title.": "Kailangang may pamagat ang anunsyo.",

    // Medicine categories, forms & units (live DB rows)
    "Analgesic": "Pampawala ng Sakit",
    "Antiasthma": "Para sa Hika",
    "Antibiotic": "Antibayotiko",
    "Antidiabetic": "Para sa Diyabetis",
    "Antihistamine": "Para sa Alerdyi",
    "Antihypertensive": "Para sa Altapresyon",
    "Antispasmodic": "Para sa Hilab ng Tiyan",
    "Dermatological": "Para sa Balat",
    "Maternal Care": "Pangangalaga sa Ina",
    "Rehydration": "Pampabalik ng Tubig sa Katawan",
    "Respiratory": "Para sa Paghinga",
    "Vitamin": "Bitamina",
    "Vitamins": "Bitamina",
    "Capsule": "Kapsula",
    "Cream": "Krema",
    "Inhaler": "Inhaler",
    "Nebule": "Nebyul",
    "Sachet": "Pakete",
    "Syrup": "Sirup",
    "Tablet": "Tableta",
    "bottle": "bote",
    "canister": "lata",
    "capsule": "kapsula",
    "nebule": "nebyul",
    "sachet": "pakete",
    "tablet": "tableta",
    "tube": "tubo",
    "unit": "yunit",

    // Month abbreviations for formatted dates
    "Jan": "Ene",
    "Feb": "Peb",
    "Mar": "Mar",
    "Apr": "Abr",
    "May": "May",
    "Jun": "Hun",
    "Jul": "Hul",
    "Aug": "Ago",
    "Sep": "Set",
    "Oct": "Okt",
    "Nov": "Nob",
    "Dec": "Dis",

    // Announcements & seeded bulletin items
    "Medical Health Care Program": "Programang Pangkalusugan",
    "Add announcement": "Magdagdag ng anunsyo",
    "Featured": "Tampok",
    "Standard": "Karaniwan",
    "Backdrop": "Larawan",
    "No health announcement matches that view.": "Walang anunsyong pangkalusugan na tugma sa napiling salaan.",
    "Published": "Nakalathala",
    "Unfeature": "Alisin sa tampok",
    "Feature": "Itampok",
    "Delete": "Tanggalin",
    "Update announcement": "Baguhin ang anunsyo",
    "Saved text replaces the published item; the public bulletin picks the change up on its own.":
      "Papalitan ng na-save na teksto ang nakalathalang anunsyo; kusang lalabas ang pagbabago sa pampublikong bulletin.",
    "A new item is published on the chosen station page as soon as it is saved. Choose All barangays for a station-wide notice.":
      "Agad na malalathala ang bagong anunsyo sa napiling pahina ng istasyon kapag na-save. Piliin ang Lahat ng barangay para sa pangkalahatang paunawa.",
    "Saved text and station scope replace the published item; the station page picks the change up on its own.":
      "Papalitan ng na-save na teksto at saklaw ng istasyon ang nakalathalang anunsyo; kusang lalabas ang pagbabago sa pahina ng istasyon.",
    "Feature this item on the public bulletin": "Itampok ang anunsyong ito sa pampublikong bulletin",

    // Seeded announcements (ANN-0001 through ANN-0008)
    "Free Blood Pressure & Hypertension Screening": "Libreng Pagsusuri ng Presyon ng Dugo at Altapresyon",
    "Walk-in blood pressure checks and free Losartan/Amlodipine maintenance refills for seniors every Tuesday and Thursday morning.":
      "Libreng pagsusuri ng presyon ng dugo at gamot na Losartan/Amlodipine para sa mga nakatatanda tuwing Martes at Huwebes ng umaga.",
    "Seniors screened": "Mga nakatatandang nasuri",
    "Municipal Child Immunization & Flu Shot Drive": "Pambayang Kampanya sa Bakuna ng Bata at Trangkaso",
    "Routine infant vaccines and seasonal flu shots available free at every health station with BHW purok follow-ups.":
      "Libreng nakatakdang bakuna para sa mga sanggol at bakuna laban sa trangkaso sa bawat istasyong pangkalusugan kasama ang pagbisita ng BHW sa purok.",
    "Immunization rate": "Antas ng pagbabakuna",
    "Saturday Morning Prenatal & Maternal Check-ups": "Pagsusuri sa mga Buntis at Ina Tuwing Sabado ng Umaga",
    "Dedicated midwife consultations, ferrous sulfate + folic acid refills, and safe-delivery birth planning for expectant mothers.":
      "Nakalaang konsultasyon sa komadrona, libreng bitaminang ferrous sulfate at folic acid, at pagpaplano ng ligtas na panganganak para sa mga buntis.",
    "Mothers enrolled": "Mga inang nakatala",
    "Barangay 4S Dengue Prevention & Clean-Up": "Kampanyang 4S at Paglilinis laban sa Dengue",
    "Search and destroy mosquito breeding sites across all puroks, plus free dengue fever early screening at station triage.":
      "Paghahanap at pagpuksa sa pinamumugaran ng lamok sa lahat ng purok, kasama ang libreng maagang pagsusuri sa lagnat na dengue sa istasyon.",
    "Barangays active": "Mga aktibong barangay",
    "Schoolchildren Deworming & Hygiene Campaign": "Kampanya sa Pagpupurga at Kalinisan ng mga Mag-aaral",
    "Free deworming tablets for ages 1 to 14 coordinated with elementary schools and Barangay Nutrition Scholars.":
      "Libreng tableta ng pampurga para sa edad 1 hanggang 14 katuwang ang mga paaralang elementarya at Barangay Nutrition Scholars.",
    "Children reached": "Mga batang naabot",
    "Botika ng Barangay Maintenance Medicine Pickup": "Pagkuha ng Gamot sa Botika ng Barangay",
    "Check live shelf availability online before heading to your station for free essential medicines and maintenance refills.":
      "Tingnan muna online ang aktwal na imbentaryo bago pumunta sa istasyon para sa libreng pangunahing gamot.",
    "Essential lines": "Mga pangunahing gamot",
    "Alawihao Free Anti-Rabies Pet Vaccination Clinic": "Libreng Bakuna laban sa Rabis para sa mga Alagang Hayop sa Alawihao",
    "Municipal Agriculture & Alawihao BHS joint free rabies vaccination for dogs and cats at the Alawihao covered court.":
      "Pinagsamang libreng bakuna laban sa rabis para sa aso at pusa sa covered court ng Alawihao.",
    "Pets vaccinated": "Mga alagang nabakunahan",
    "Barangay I Supplemental Nutrition Feeding": "Karagdagang Pagpapakain para sa Nutrisyon sa Barangay I",
    "Daily fortified hot meals and monthly weight monitoring for undernourished toddlers at Barangay I Poblacion.":
      "Araw-araw na masustansyang mainit na pagkain at buwanang pagtimbang para sa mga batang kulang sa nutrisyon sa Barangay I Poblacion.",
    "Children enrolled": "Mga batang nakatala",

    // Accounts and audit
    "Station accounts": "Mga akawnt ng istasyon",
    "Main administrator only": "Punong tagapamahala lamang",
    "Add account": "Magdagdag ng akawnt",
    "No station account matches that search.": "Walang akawnt na tugma sa paghahanap.",
    "Recent account changes": "Mga huling pagbabago sa akawnt",
    "Who created, edited, disabled, reset or removed an account. The same rows are in the":
      "Sino ang gumawa, nagbago, nagpatay, nag-reset, o nagtanggal ng akawnt. Makikita ang parehong mga tala sa",
    "table for Workbench.": "talahanayan para sa Workbench.",
    "No account change has been recorded yet.": "Wala pang naitalang pagbabago sa akawnt.",
    "Main administrator": "Punong tagapamahala",
    "Barangay Staff": "Kawani ng barangay",
    "Can sign in": "Maaaring mag-sign in",
    "Switched off": "Nakapatay",
    "Unknown administrator": "Hindi kilalang tagapamahala",
    "Edited": "Binago",
    "Disabled": "Pinatay",
    "Enabled": "Binuksan",
    "Password reset": "Pag-reset ng kontrasenyas",
    "Removed": "Inalis",
    "Restored": "Ibinalik",
    "accounts ·": "akawnt ·",
    "main admin ·": "punong tagapamahala ·",
    "switched off": "nakapatay",
    " · you": " · ikaw",
    "Edit": "Baguhin",
    "Reset password": "I-reset ang kontrasenyas",
    "Delete account": "Tanggalin ang akawnt",
    "Delete this account? It moves to the Archive and can be restored later. Press Confirm to go ahead.":
      "Tanggalin ang akawnt na ito? Ililipat ito sa Sinupan at maaaring ibalik mamaya. Pindutin ang Kumpirmahin upang ituloy.",
    "Save account": "I-save ang akawnt",
    "Not a barangay station": "Hindi istasyon ng barangay",
    "This account can sign in": "Maaaring mag-sign in ang akawnt na ito",
    "The account can sign in as soon as it is saved. Passwords are stored as salted hashes, never as text.":
      "Maaaring mag-sign in agad ang akawnt kapag na-save. Iniimbak ang kontrasenyas bilang ligtas na hash, hindi bilang karaniwang teksto.",
    "The account can sign in as soon as it is saved. Passwords are stored as hashes, never as text.":
      "Maaaring mag-sign in agad ang akawnt kapag na-save. Iniimbak ang kontrasenyas bilang hash, hindi bilang karaniwang teksto.",
    "Saving the form applies the new name, username, role and status. A password typed here also replaces the old one and signs that account out everywhere.":
      "Kapag na-save, ilalapat ang bagong pangalan, pangalan ng user, tungkulin, at kalagayan. Kung may inilagay na bagong kontrasenyas, papalitan nito ang luma at isa-sign out ang akawnt sa lahat ng aparato.",
    "Leave blank to keep the password": "Iwanang blangko upang panatilihin ang kontrasenyas",
    "At least 8 characters": "Hindi bababa sa 8 karakter",
    "Saved. The change applies at that account’s next sign-in.":
      "Na-save. Gagana ang pagbabago sa susunod na pag-sign in ng akawnt na iyon.",
    "A full name and a username are both needed.": "Kailangan ang buong pangalan at pangalan ng user.",
    "A new account needs a password of at least 8 characters.":
      "Kailangan ng bagong akawnt ng kontrasenyas na hindi bababa sa 8 karakter.",
    "A replacement password needs at least 8 characters.":
      "Dapat hindi bababa sa 8 karakter ang kapalit na kontrasenyas.",
    "A name needs between 3 and 60 characters.": "Dapat 3 hanggang 60 karakter ang pangalan.",
    "A username is 3 to 24 characters: lowercase letters, digits, dot, dash or underscore.":
      "Ang pangalan ng user ay 3 hanggang 24 karakter: maliliit na titik, numero, tuldok, gitling, o salungguhit.",
    "A password needs at least 8 characters.": "Dapat hindi bababa sa 8 karakter ang kontrasenyas.",
    "This is the last active main administrator — keep one account that can manage accounts.":
      "Ito ang huling aktibong punong tagapamahala — kailangang mag-iwan ng isang akawnt na maaaring mamahala ng mga akawnt.",
    "You cannot switch off the account you are signed in with.":
      "Hindi mo maaaring patayin ang akawnt na kasalukuyan mong gamit.",
    "You cannot remove the account you are signed in with.":
      "Hindi mo maaaring tanggalin ang akawnt na kasalukuyan mong gamit.",
    "The last active main administrator cannot be removed.":
      "Hindi maaaring tanggalin ang huling aktibong punong tagapamahala.",
    "Choose one of the 25 barangay stations.": "Pumili ng isa sa 25 istasyon ng barangay.",
    "Choose one of the 25 barangays for that account.": "Pumili ng isa sa 25 barangay para sa akawnt na iyon.",
    "Choose one of the 25 barangay stations, or All barangays.":
      "Pumili ng isa sa 25 istasyon ng barangay, o Lahat ng barangay.",
    "Account deleted; its sessions ended.": "Natanggal ang akawnt; natapos ang mga sesyon nito.",
    "Password replaced; every session for this account ended.":
      "Napalitan ang kontrasenyas; natapos ang lahat ng sesyon ng akawnt na ito.",
    "Saved without changing a field.": "Na-save nang walang binagong patlang.",
    "Switched on": "Nakabukas",
    "no station": "walang istasyon",

    // Archive
    "Restore": "Ibalik",
    "Deleted": "Tinanggal",
    "Deleted medicines": "Mga tinanggal na gamot",
    "Deleted accounts": "Mga tinanggal na akawnt",
    "Deleted announcements": "Mga tinanggal na anunsyo",
    "Units kept": "Mga yunit na naitago",
    "Deleted medicines, accounts and bulletin posts wait here instead of being erased. Restore one to put it back exactly where it left off.":
      "Dito muna iniingatan ang mga tinanggal na gamot, akawnt, at anunsyo sa halip na tuluyang burahin. Ibalik ang isa upang bumalik ito sa dati nitong kinalalagyan.",
    "Deleted medicines and bulletin posts from this station wait here instead of being erased. Restore one to put it back exactly where it left off.":
      "Dito muna iniingatan ang mga tinanggal na gamot at anunsyo ng istasyong ito sa halip na tuluyang burahin. Ibalik ang isa upang bumalik ito sa dati nitong kinalalagyan.",
    "The shelf line keeps every station's count, so restoring brings the stock back with it.":
      "Iniingatan pa rin ang bilang ng bawat istasyon, kaya kasamang babalik ang stock kapag ibinalik ang gamot.",
    "Restoring an account switches it back on, so it can sign in again right away.":
      "Kapag ibinalik ang akawnt, muli itong mabubuksan at makakapag-sign in agad.",
    "No medicine is in the archive.": "Walang gamot sa sinupan.",
    "No account is in the archive.": "Walang akawnt sa sinupan.",
    "No announcement is in the archive.": "Walang anunsyo sa sinupan.",
    "Restoring a bulletin post puts it back on the bulletin, on the same station as before.":
      "Kapag ibinalik, babalik ang anunsyo sa bulletin ng dati nitong istasyon.",
    "bulletin post kept": "anunsyong naitago",
    "bulletin posts kept": "anunsyong naitago",
    "medicine ·": "gamot ·",
    "medicines ·": "gamot ·",
    "account kept": "akawnt na naitago",
    "accounts kept": "akawnt na naitago",
    "Account moved to the archive; changes stay listed there.":
      "Inilipat ang akawnt sa sinupan; nananatiling nakalista rito ang mga pagbabago.",
    "Account taken out of the archive; it can sign in again.":
      "Ibinalik ang akawnt mula sa sinupan; maaari na itong mag-sign in muli.",

    // Appearance
    "Saved in this browser": "Naka-save sa browser na ito",
    "Preset": "Tema",
    "Applied on the click.": "Agad na inilalapat sa pagpindot.",
    "System": "Sistema",
    "follows this device's light or dark setting as it changes.":
      "sumusunod sa maliwanag o madilim na ayos ng aparato kapag nagbago ito.",
    "Console": "Madilim",
    "Graphite": "Grapito",
    "Paper": "Papel",
    "Sand": "Buhangin",
    "Dark, lime accent": "Madilim, kulay-dayap",
    "Dark, ice accent": "Madilim, kulay-yelo",
    "Light, forest accent": "Maliwanag, kulay-gubat",
    "Light, teal accent": "Maliwanag, kulay-dagat",
    "Follows this device": "Sumusunod sa aparatong ito",
    "Table density": "Sikip ng talahanayan",
    "How much air each row gets in the inventory and the programme.":
      "Gaano kaluwag ang pagitan ng bawat hanay sa imbentaryo at mga programa.",
    "Comfortable": "Maluwag",
    "Compact": "Masikip",
    "comfortable rows": "maluwag na hanay",
    "compact rows": "masikip na hanay",
    "Reset to default": "Ibalik sa dati",
    "Saved in this browser only. The public site keeps its own look.":
      "Naka-save sa browser na ito lamang. Mananatili ang sariling hitsura ng pampublikong site.",
    "Re-read the running backend.": "Basahing muli ang tumatakbong server.",

    // Connection and server messages
    "Database unreachable": "Hindi maabot ang database",
    "Database online": "Online ang database",
    "The health check did not answer.": "Hindi sumagot ang pagsusuri ng koneksyon.",
    "The backend did not answer.": "Hindi sumagot ang server.",
    "MySQL is answering.": "Tumutugon ang MySQL.",
    "MySQL did not answer.": "Hindi sumagot ang MySQL.",
    "Your session ended — sign in again.": "Natapos ang iyong sesyon — mag-sign in muli.",
    "Nothing changed — ": "Walang nabago — ",
    "Cannot read the account history — ": "Hindi mabasa ang kasaysayan ng akawnt — ",
    "Cannot read the accounts — ": "Hindi mabasa ang mga akawnt — ",
    "Cannot reach the backend — ": "Hindi maabot ang server — ",
    "Added an announcement.": "Naidagdag ang anunsyo."
  };

  function tr(value) {
    return MAP[value] || (window.CENTER_GO_FILIPINO || {})[value] || value;
  }

  function pattern(text) {
    var match;

    // Station option labels and account audit metadata.
    match = text.match(/^(.+) \u00b7 main station$/);
    if (match) return match[1] + " \u00b7 punong istasyon";

    match = text.match(/^(.+) station only$/);
    if (match) return "Istasyon ng " + match[1] + " lamang";

    match = text.match(/^(.+) \u00b7 you$/);
    if (match) return match[1] + " \u00b7 ikaw";

    // Summary strips.
    match = text.match(/^(\d+) selected \u00b7 (.+)$/);
    if (match) return match[1] + " ang napili \u00b7 " + tr(match[2]);

    match = text.match(/^([\d,]+) units?$/);
    if (match) return match[1] + " yunit";

    match = text.match(/^(\d+) forms?$/);
    if (match) return match[1] + " anyo";

    match = text.match(/^(.+) \u00b7 (Capsule|Cream|Inhaler|Nebule|Sachet|Syrup|Tablet)$/);
    if (match) return tr(match[1]) + " \u00b7 " + tr(match[2]);

    match = text.match(/^(Capsule|Cream|Inhaler|Nebule|Sachet|Syrup|Tablet) \u00b7 ([a-z]+)$/);
    if (match) return tr(match[1]) + " \u00b7 " + tr(match[2]);

    if (/^(?:Capsule|Cream|Inhaler|Nebule|Sachet|Syrup|Tablet) [\d,]+(?: \u00b7 (?:Capsule|Cream|Inhaler|Nebule|Sachet|Syrup|Tablet) [\d,]+)*$/.test(text)) {
      return text.replace(/\b(Capsule|Cream|Inhaler|Nebule|Sachet|Syrup|Tablet)\b/g, function (form) {
        return tr(form);
      });
    }

    match = text.match(/^(here|across 25 stations) \u00b7 reorder ([\d,]+)$/);
    if (match) {
      return (match[1] === "here" ? "dito" : "sa 25 istasyon") +
        " \u00b7 reorder sa " + match[2];
    }

    match = text.match(/^(\d+)d left$/);
    if (match) return match[1] + " araw ang natitira";

    match = text.match(/^(\d{1,2}) ([A-Z][a-z]{2}) (\d{4})(, \d{1,2}:\d{2})?$/);
    if (match) return match[1] + " " + tr(match[2]) + " " + match[3] + (match[4] || "");

    match = text.match(/^(\S+) \u00b7 ([\d,]+) on hand, reorder at ([\d,]+)$/);
    if (match) {
      return match[1] + " \u00b7 " + match[2] + " ang nasa estante, reorder sa " + match[3];
    }

    // Movement list.
    match = text.match(/^(Restocked|Dispensed)(?: at (.+))? \u00b7 now ([\d,]+) on hand$/);
    if (match) {
      return (match[1] === "Restocked" ? "Nagdagdag ng stock" : "Namahagi") +
        (match[2] ? " sa " + match[2] : "") + " \u00b7 " + match[3] + " na ang nasa estante";
    }

    // Modal copy.
    match = text.match(
      /^How many (.+?)s of (.+) came in\? They are added to the ([\d,]+) on hand at (.+)\.$/
    );
    if (match) {
      return "Ilang " + tr(match[1]) + " ng " + match[2] + " ang dumating? Idaragdag ito sa " +
        match[3] + " na nasa estante sa " + match[4] + ".";
    }

    match = text.match(
      /^How many (.+?)s of (.+) went out\? They are taken off the ([\d,]+) on hand at (.+)\.$/
    );
    if (match) {
      return "Ilang " + tr(match[1]) + " ng " + match[2] + " ang lumabas? Ibabawas ito sa " +
        match[3] + " na nasa estante sa " + match[4] + ".";
    }

    match = text.match(/^A new line opens with its count at (.+)\. The other 24 stations start at zero\.$/);
    if (match) {
      return "Magsisimula ang bilang ng bagong gamot sa " + match[1] +
        ". Ang iba pang 24 istasyon ay magsisimula sa zero.";
    }

    match = text.match(/^On hand at (.+)$/);
    if (match) return "Nasa estante sa " + match[1];

    // Row tooltips & links.
    match = text.match(/^Open (.+) in Inventory at (.+)$/);
    if (match) return "Buksan ang " + match[1] + " sa Imbentaryo ng " + match[2];

    match = text.match(/^Open (.+) in Inventory$/);
    if (match) return "Buksan ang " + match[1] + " sa Imbentaryo";

    match = text.match(/^Open the medicine list for (.+)$/);
    if (match) return "Buksan ang listahan ng gamot para sa " + match[1];

    match = text.match(/^Select (.+)$/);
    if (match) return "Piliin ang " + match[1];

    match = text.match(/^Edit (.+)$/);
    if (match) return "Baguhin ang " + match[1];

    // Appearance summary.
    match = text.match(/^\u00b7 (.+) now$/);
    if (match) return "\u00b7 " + tr(match[1]) + " ngayon";

    match = text.match(/^\u00b7 (comfortable|compact) rows$/);
    if (match) return "\u00b7 " + tr(match[1] + " rows");

    match = text.match(
      /^(.+?)(?: \((.+)\))?, (comfortable rows|compact rows)\. Saved in this browser; the public site is not affected\.$/
    );
    if (match) {
      return tr(match[1]) + (match[2] ? " (" + tr(match[2]) + ")" : "") +
        ", " + tr(match[3]) + ". Naka-save sa browser na ito; hindi apektado ang pampublikong site.";
    }

    // Database chip: "Database online · 4 ms" and its tooltip.
    match = text.match(/^Database online( \u00b7 \d+ ms)?$/);
    if (match) return "Online ang database" + (match[1] || "");

    match = text.match(/^MySQL (.+) as (.+) on (.+)$/);
    if (match) return "MySQL " + match[1] + " bilang " + match[2] + " sa " + match[3];

    // Confirm prompts.
    match = text.match(/^Remove (.+) from the shelf\? It moves to the Archive\. Press Confirm to go ahead\.$/);
    if (match) {
      return "Alisin ang " + match[1] +
        " sa estante? Ililipat ito sa Sinupan. Pindutin ang Kumpirmahin upang ituloy.";
    }

    match = text.match(/^Delete \u201C(.+)\u201D\? It moves to the Archive\. Press Confirm to go ahead\.$/);
    if (match) {
      return "Tanggalin ang \u201C" + match[1] +
        "\u201D? Ililipat ito sa Sinupan. Pindutin ang Kumpirmahin upang ituloy.";
    }

    match = text.match(
      /^Delete (.+)\? Their session ends and the account moves to the Archive, where you can restore it\. Press Confirm to go ahead\.$/
    );
    if (match) {
      return "Tanggalin ang akawnt ni " + match[1] +
        "? Matatapos ang sesyon nito at ililipat ang akawnt sa Sinupan, kung saan maaari mo itong ibalik. Pindutin ang Kumpirmahin upang ituloy.";
    }

    match = text.match(
      /^Type a new password for (.+)\. Saving it signs that account out everywhere\.$/
    );
    if (match) {
      return "Maglagay ng bagong kontrasenyas para kay " + match[1] +
        ". Kapag na-save, isa-sign out ang akawnt na iyon sa lahat ng aparato.";
    }

    match = text.match(/^Nothing changed \u2014 (.+)$/);
    if (match) return "Walang nabago \u2014 " + (MAP[match[1]] || match[1]);

    match = text.match(/^Cannot read the account history \u2014 (.+)$/);
    if (match) return "Hindi mabasa ang kasaysayan ng akawnt \u2014 " + (MAP[match[1]] || match[1]);

    match = text.match(/^Cannot read the accounts \u2014 (.+)$/);
    if (match) return "Hindi mabasa ang mga akawnt \u2014 " + (MAP[match[1]] || match[1]);

    match = text.match(/^Cannot reach the backend \u2014 (.+)$/);
    if (match) return "Hindi maabot ang server \u2014 " + (MAP[match[1]] || match[1]);

    // Server replies shown in toasts.
    match = text.match(/^Restocked (\d+) units? at ([^.]+)\.$/);
    if (match) return "Nagdagdag ng " + match[1] + " yunit sa " + match[2] + ".";

    match = text.match(/^Dispensed (\d+) units? at ([^.]+)\.$/);
    if (match) return "Namahagi ng " + match[1] + " yunit sa " + match[2] + ".";

    match = text.match(/^Added (.+) with (\d+) units at (.+)\.$/);
    if (match) return "Idinagdag ang " + match[1] + " na may " + match[2] + " yunit sa " + match[3] + ".";

    match = text.match(/^Featured \u201C(.+)\u201D on the public bulletin\.$/);
    if (match) return "Itinampok ang \u201C" + match[1] + "\u201D sa pampublikong bulletin.";

    match = text.match(/^Removed \u201C(.+)\u201D from the featured list\.$/);
    if (match) return "Inalis ang \u201C" + match[1] + "\u201D sa listahan ng mga tampok.";

    match = text.match(/^Created (.+) \((.+)\)\.$/);
    if (match) return "Nilikha ang akawnt ni " + match[1] + " (" + tr(match[2]) + ").";

    match = text.match(/^Saved (.+)\.$/);
    if (match) return "Na-save ang " + match[1] + ".";

    match = text.match(/^New password set for (.+)\.$/);
    if (match) return "Naitakda ang bagong kontrasenyas para kay " + match[1] + ".";

    match = text.match(/^Removed (.+)\.$/);
    if (match) return "Inalis ang " + match[1] + ".";

    match = text.match(/^Restocked (\d+) units? at (.+)\. (.+) is now at ([\d,]+) here\.$/);
    if (match) {
      return "Nagdagdag ng " + match[1] + " yunit sa " + match[2] + ". Nasa " + match[4] +
        " na ngayon ang " + match[3] + " dito.";
    }

    match = text.match(/^Dispensed (\d+) units? at (.+)\. (.+) is now at ([\d,]+) here\.$/);
    if (match) {
      return "Namahagi ng " + match[1] + " yunit sa " + match[2] + ". Nasa " + match[4] +
        " na ngayon ang " + match[3] + " dito.";
    }

    match = text.match(/^(Restocked|Dispensed) (\d+) units on (\d+) shelf lines?(?:, (\d+) refused)?\.$/);
    if (match) {
      return (match[1] === "Restocked" ? "Nagdagdag ng stock" : "Namahagi") +
        " ng " + match[2] + " yunit sa " + match[3] + " linya ng estante" +
        (match[4] ? ", " + match[4] + " ang tinanggihan" : "") + ".";
    }

    match = text.match(/^(.+) \((MED-\d+)\) is in the archive\. Restore it from the Archive tab\.$/);
    if (match) {
      return "Nasa sinupan na ang " + match[1] + " (" + match[2] +
        "). Ibalik ito mula sa tab na Sinupan.";
    }

    match = text.match(/^(.+) \((MED-\d+)\) is back on the shelves\.$/);
    if (match) return "Bumalik na sa estante ang " + match[1] + " (" + match[2] + ").";

    match = text.match(/^\u201C(.+)\u201D is in the archive\. Restore it from the Archive tab\.$/);
    if (match) {
      return "Nasa sinupan na ang \u201C" + match[1] +
        "\u201D. Ibalik ito mula sa tab na Sinupan.";
    }

    match = text.match(/^\u201C(.+)\u201D is back on the bulletin\.$/);
    if (match) return "Bumalik na sa bulletin ang \u201C" + match[1] + "\u201D.";

    match = text.match(/^No archived announcement has id (.+)\.$/);
    if (match) return "Walang anunsyo sa sinupan na may ID na " + match[1] + ".";

    match = text.match(/^Moved (.+) to the archive\.$/);
    if (match) return "Inilipat sa sinupan si " + match[1] + ".";

    match = text.match(/^Restored (.+)\. It can sign in again\.$/);
    if (match) return "Ibinalik si " + match[1] + ". Maaari na itong mag-sign in muli.";

    match = text.match(/^No archived medicine has code (.+)\.$/);
    if (match) return "Walang gamot sa sinupan na may kodigong " + match[1] + ".";

    match = text.match(/^No archived account has the id (.+)\.$/);
    if (match) return "Walang akawnt sa sinupan na may ID na " + match[1] + ".";

    match = text.match(/^The username (.+) belongs to an account in the archive\. Restore that account or choose another username\.$/);
    if (match) {
      return "Ang pangalan ng user na " + match[1] +
        " ay pagmamay-ari ng isang akawnt sa sinupan. Ibalik ang akawnt na iyon o pumili ng ibang pangalan ng user.";
    }

    match = text.match(/^The username (.+) now belongs to an active account, so this one cannot come back\.$/);
    if (match) {
      return "Ang pangalan ng user na " + match[1] +
        " ay gamit na ng isang aktibong akawnt ngayon, kaya hindi na ito maibabalik.";
    }

    match = text.match(/^Cannot read the archive \u2014 (.+)$/);
    if (match) return "Hindi mabasa ang sinupan \u2014 " + match[1];

    match = text.match(/^\u201C(.+)\u201D is off the bulletin\.$/);
    if (match) return "Wala na sa bulletin ang \u201C" + match[1] + "\u201D.";

    match = text.match(/^Added (.+) with (\d+) units at (.+)\. (MED-\d+) is on the shelf\.$/);
    if (match) {
      return "Idinagdag ang " + match[1] + " na may " + match[2] + " yunit sa " + match[3] +
        ". Nasa estante na ang " + match[4] + ".";
    }

    match = text.match(/^Added an announcement\. (ANN-\d+) is on the bulletin\.$/);
    if (match) return "Nakapagdagdag ng anunsyo. Nasa bulletin na ang " + match[1] + ".";

    match = text.match(/^Updated (\S+) \u2014 (.+), reorder at ([\d,]+)\.$/);
    if (match) {
      return "Nabago ang " + match[1] + " \u2014 " + match[2] + ", reorder sa " + match[3] + ".";
    }

    match = text.match(/^Updated (\S+) \u2014 (.+)\.$/);
    if (match) return "Nabago ang " + match[1] + " \u2014 " + match[2] + ".";

    match = text.match(/^The username (.+) is already taken\.$/);
    if (match) return "Ginagamit na ang pangalan ng user na " + match[1] + ".";

    match = text.match(/^No shelf line has code (.+)\.$/);
    if (match) return "Walang gamot sa estante na may kodigong " + match[1] + ".";

    match = text.match(/^No announcement has id (.+)\.$/);
    if (match) return "Walang anunsyong may ID na " + match[1] + ".";

    match = text.match(/^No account with the id (.+)\.$/);
    if (match) return "Walang akawnt na may ID na " + match[1] + ".";

    match = text.match(/^(\d+) stations out$/);
    if (match) return match[1] + " istasyon ang ubos";

    match = text.match(/^(.+) \u00b7 (.+) \u00b7 ([\d,]+) of 25 stations low(?: \(([\d,]+) out\))?$/);
    if (match) {
      return tr(match[1]) + " \u00b7 " + tr(match[2]) + " \u00b7 " + match[3] +
        " sa 25 istasyon ang mababa" + (match[4] ? " (" + match[4] + " ubos)" : "");
    }

    match = text.match(/^(MED-\d+) \u00b7 ([\d,]+) total \u00b7 lowest at (.+) \(([\d,]+)\)$/);
    if (match) {
      return match[1] + " \u00b7 " + match[2] + " kabuuan \u00b7 pinakamababa sa " +
        match[3] + " (" + match[4] + ")";
    }

    match = text.match(/^Created as (.+) at (.+)\.$/);
    if (match) return "Nilikha bilang " + tr(match[1]) + " sa " + match[2] + ".";

    match = text.match(/^Created as (.+)\.$/);
    if (match) return "Nilikha bilang " + tr(match[1]) + ".";

    // Audit detail is one line made of several segments.
    var detail = text;
    var segments = [
      [/^Name: /, "Pangalan: "],
      [/^Username: /, "Pangalan ng user: "],
      [/^Role: /, "Tungkulin: "],
      [/^Station: /, "Istasyon: "],
      [/; Name: /, "; Pangalan: "],
      [/; Username: /, "; Pangalan ng user: "],
      [/; Role: /, "; Tungkulin: "],
      [/; Station: /, "; Istasyon: "]
    ];
    var changed = false;
    for (var i = 0; i < segments.length; i++) {
      if (segments[i][0].test(detail)) {
        detail = detail.replace(segments[i][0], segments[i][1]);
        changed = true;
      }
    }
    if (changed) {
      return detail
        .replace(/\bMain administrator\b/g, MAP["Main administrator"])
        .replace(/\bBarangay Staff\b/g, MAP["Barangay Staff"])
        .replace(/\bno station\b/g, MAP["no station"])
        .replace(/\bSwitched on\b/g, MAP["Switched on"])
        .replace(/\bSwitched off\b/g, MAP["Switched off"]);
    }

    return null;
  }

  window.CENTER_GO_FILIPINO_ADMIN = MAP;
  window.CENTER_GO_ADMIN_PATTERNS = [pattern];
})();
