package com.moonyeonsig.parentsradio.ui

import com.moonyeonsig.parentsradio.data.LibraryKind

/**
 * 저장된 곡 보관함 탭과 내려받기 창에 쓰는 안내 문구 묶음.
 *
 * `트로트` 탭은 "노래 · 가수 · 애창곡 · 음악팩", `불경` 탭은 "불경 · 스님 · 즐겨찾기 · 불경팩"처럼
 * 같은 화면([LibraryTabContent], [MusicDownloadDialog])을 각 탭에 맞는 말로 보여 주기 위해 쓴다.
 */
data class LibraryLabels(
    val kind: LibraryKind,
    val tabLabel: String,

    // 지금 듣는 곡 카드
    val nowPlayingLabel: String,
    val noTitle: String,
    val pickPrompt: String,
    val artistUnknown: String,

    // 검색·목록
    val searchPlaceholder: String,
    val downloadButton: String,
    val savedSummary: (count: Int, sizeText: String) -> String,
    val hint: String,
    val countAll: (total: Int) -> String,
    val countFiltered: (found: Int, total: Int) -> String,
    val emptyFilter: String,
    val longPressLabel: String,

    // 즐겨찾기(애창곡)
    val favoriteButton: String,
    val favoriteBadge: String,
    val favoriteAdd: String,
    val favoriteRemove: String,

    // 빈 화면 안내
    val emptyTitle: String,
    val emptyBody: String,
    val emptyHint: String,

    // 화면 위에 잠깐 보여 주는 안내 문구
    val noSongsMessage: String,
    val noPlayableMessage: String,
    val noFavoritesMessage: String,
    val favoritesAllHiddenMessage: String,
    val favoritesPlayingMessage: (count: Int) -> String,
    val hiddenSongClickMessage: String,
    val favoriteAddedMessage: String,
    val favoriteRemovedMessage: String,
    val playFirstMessage: String,

    // 내려받기 창
    val downloadDialogTitle: String,
    val packWord: String,
    val packSectionTitle: String,
    val noPacksText: String,
    val addPackButton: String,
    val packFormTitle: String,
    val packTitleLabel: String,
    val noPacksRegisteredMessage: String,
    val defaultPackTitle: (number: Int) -> String,
    val zipHint: String,
    val manageSectionTitle: String,
    val storedSummary: (count: Int, sizeText: String) -> String,
    val deleteAllConfirm: String,
    val localOnlyNote: String,
    val deletePackConfirm: String,
    val nothingAddedMessage: String
)

val TROT_LABELS = LibraryLabels(
    kind = LibraryKind.TROT,
    tabLabel = "트로트",

    nowPlayingLabel = "지금 듣는 노래",
    noTitle = "노래 제목 없음",
    pickPrompt = "노래를 골라 주세요",
    artistUnknown = "가수 정보 없음",

    searchPlaceholder = "노래 제목이나 가수로 찾기",
    downloadButton = "음악 내려받기",
    savedSummary = { count, sizeText -> "저장된 노래 ${count}곡 · $sizeText · 인터넷 없이 재생" },
    hint = "※ 노래를 꾹 누르면 애창곡 · 반복 · 듣지 않기 · 삭제",
    countAll = { total -> "전체 ${total}곡" },
    countFiltered = { found, total -> "찾은 노래 ${found}곡 / 전체 ${total}곡" },
    emptyFilter = "찾는 노래가 없어요.\n검색어를 지우거나 '전체' 가수를 눌러 보세요.",
    longPressLabel = "노래 메뉴 열기",

    favoriteButton = "애창곡",
    favoriteBadge = "⭐ 애창곡",
    favoriteAdd = "⭐ 애창곡 등록",
    favoriteRemove = "☆ 애창곡 해제",

    emptyTitle = "아직 저장된 노래가 없어요",
    emptyBody = "가족이 트로트 음악을 한 번 넣어 두면\n부모님은 큰 버튼 하나로 평생 듣는 노래를 들을 수 있어요.\n인터넷 없이도 재생되고 휴대폰 데이터도 쓰지 않아요.",
    emptyHint = "구글 드라이브 링크로 자동으로 받거나,\n휴대폰에 받아 둔 ZIP 파일을 그대로 넣을 수 있어요.",

    noSongsMessage = "재생할 노래가 없어요.",
    noPlayableMessage = "재생할 수 있는 노래가 없어요.\n듣지 않기로 설정된 노래는 꾹 눌러 다시 듣기로 바꿀 수 있어요.",
    noFavoritesMessage = "아직 애창곡이 없어요.\n노래를 꾹 눌러 애창곡으로 등록해 보세요!",
    favoritesAllHiddenMessage = "애창곡이 모두 듣지 않기로 되어 있어요.\n꾹 눌러 다시 듣기로 바꿔 주세요.",
    favoritesPlayingMessage = { count -> "⭐ 애창곡 ${count}곡을 재생해요." },
    hiddenSongClickMessage = "듣지 않기로 설정된 노래예요.\n꾹 눌러 '다시 듣기'를 선택해 주세요.",
    favoriteAddedMessage = "⭐ 애창곡으로 등록했어요.",
    favoriteRemovedMessage = "애창곡에서 해제했어요.",
    playFirstMessage = "먼저 노래를 재생해 주세요.",

    downloadDialogTitle = "음악 내려받기",
    packWord = "음악팩",
    packSectionTitle = "① 자동으로 내려받기 (음악팩)",
    noPacksText = "아직 등록된 음악팩 주소가 없어요.\n가족이 아래에서 구글 드라이브 링크를 한 번 등록해 두면, 여기에서 큰 버튼 하나로 내려받을 수 있어요.",
    addPackButton = "＋ 음악팩 주소 추가하기",
    packFormTitle = "음악팩 주소 입력",
    packTitleLabel = "이름 (예: 트로트 100곡)",
    noPacksRegisteredMessage = "등록된 음악팩 주소가 없어요.\n아래에서 음악팩 주소를 먼저 추가해 주세요.",
    defaultPackTitle = { number -> "음악팩 ${number}" },
    zipHint = "가족이 미리 받아 둔 음악 ZIP 파일을 고르면 바로 저장하고 목록에 나타나요.",
    manageSectionTitle = "③ 저장된 음악 관리",
    storedSummary = { count, sizeText -> "지금 저장된 노래: ${count}곡 · $sizeText" },
    deleteAllConfirm = "정말 저장된 노래를 모두 지울까요?\n지우면 다시 내려받아야 들을 수 있어요.",
    localOnlyNote = "노래는 이 휴대폰 안에만 저장돼요.\n인터넷 없이 재생되고 휴대폰 데이터(0 MB)를 쓰지 않아요.",
    deletePackConfirm = "이 음악팩 주소를 지울까요?\n(이미 내려받은 노래는 그대로 남아 있어요.)",
    nothingAddedMessage = "추가할 수 있는 노래가 없었어요."
)

val BUDDHIST_LABELS = LibraryLabels(
    kind = LibraryKind.BUDDHIST,
    tabLabel = "불경",

    nowPlayingLabel = "지금 듣는 불경",
    noTitle = "불경 제목 없음",
    pickPrompt = "불경을 골라 주세요",
    artistUnknown = "스님 정보 없음",

    searchPlaceholder = "불경이나 스님 이름으로 찾기",
    downloadButton = "불경 내려받기",
    savedSummary = { count, sizeText -> "저장된 불경 ${count}곡 · $sizeText · 인터넷 없이 재생" },
    hint = "※ 불경을 꾹 누르면 즐겨찾기 · 반복 · 듣지 않기 · 삭제",
    countAll = { total -> "전체 ${total}곡" },
    countFiltered = { found, total -> "찾은 불경 ${found}곡 / 전체 ${total}곡" },
    emptyFilter = "찾는 불경이 없어요.\n검색어를 지우거나 '전체' 스님을 눌러 보세요.",
    longPressLabel = "불경 메뉴 열기",

    favoriteButton = "즐겨찾기",
    favoriteBadge = "⭐ 즐겨찾기",
    favoriteAdd = "⭐ 즐겨찾기 등록",
    favoriteRemove = "☆ 즐겨찾기 해제",

    emptyTitle = "아직 저장된 불경이 없어요",
    emptyBody = "가족이 불경을 한 번 넣어 두면\n부모님은 큰 버튼 하나로 불경을 마음 편히 들을 수 있어요.\n인터넷 없이도 재생되고 휴대폰 데이터도 쓰지 않아요.",
    emptyHint = "구글 드라이브 링크로 자동으로 받거나,\n휴대폰에 받아 둔 ZIP 파일을 그대로 넣을 수 있어요.",

    noSongsMessage = "재생할 불경이 없어요.",
    noPlayableMessage = "재생할 수 있는 불경이 없어요.\n듣지 않기로 설정된 불경은 꾹 눌러 다시 듣기로 바꿀 수 있어요.",
    noFavoritesMessage = "아직 즐겨찾기가 없어요.\n불경을 꾹 눌러 즐겨찾기로 등록해 보세요!",
    favoritesAllHiddenMessage = "즐겨찾기가 모두 듣지 않기로 되어 있어요.\n꾹 눌러 다시 듣기로 바꿔 주세요.",
    favoritesPlayingMessage = { count -> "⭐ 즐겨찾기 ${count}곡을 재생해요." },
    hiddenSongClickMessage = "듣지 않기로 설정된 불경이에요.\n꾹 눌러 '다시 듣기'를 선택해 주세요.",
    favoriteAddedMessage = "⭐ 즐겨찾기로 등록했어요.",
    favoriteRemovedMessage = "즐겨찾기에서 해제했어요.",
    playFirstMessage = "먼저 불경을 재생해 주세요.",

    downloadDialogTitle = "불경 내려받기",
    packWord = "불경팩",
    packSectionTitle = "① 자동으로 내려받기 (불경팩)",
    noPacksText = "아직 등록된 불경팩 주소가 없어요.\n가족이 아래에서 구글 드라이브 링크를 한 번 등록해 두면, 여기에서 큰 버튼 하나로 내려받을 수 있어요.",
    addPackButton = "＋ 불경팩 주소 추가하기",
    packFormTitle = "불경팩 주소 입력",
    packTitleLabel = "이름 (예: 불경 10편)",
    noPacksRegisteredMessage = "등록된 불경팩 주소가 없어요.\n아래에서 불경팩 주소를 먼저 추가해 주세요.",
    defaultPackTitle = { number -> "불경팩 ${number}" },
    zipHint = "가족이 미리 받아 둔 불경 ZIP 파일을 고르면 바로 저장하고 목록에 나타나요.",
    manageSectionTitle = "③ 저장된 불경 관리",
    storedSummary = { count, sizeText -> "지금 저장된 불경: ${count}곡 · $sizeText" },
    deleteAllConfirm = "정말 저장된 불경을 모두 지울까요?\n지우면 다시 내려받아야 들을 수 있어요.",
    localOnlyNote = "불경은 이 휴대폰 안에만 저장돼요.\n인터넷 없이 재생되고 휴대폰 데이터(0 MB)를 쓰지 않아요.",
    deletePackConfirm = "이 불경팩 주소를 지울까요?\n(이미 내려받은 불경은 그대로 남아 있어요.)",
    nothingAddedMessage = "추가할 수 있는 불경이 없었어요."
)

fun labelsFor(kind: LibraryKind): LibraryLabels = when (kind) {
    LibraryKind.TROT -> TROT_LABELS
    LibraryKind.BUDDHIST -> BUDDHIST_LABELS
}
