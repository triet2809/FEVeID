// Chủ dự án sửa nội dung, số liệu đã xác minh và liên kết tại đây.
export const landingContent = {
  brand: "FEVeID",
  brandDescription: "Câu lạc bộ tổ chức sự kiện",
  skipLink: "Đến nội dung chính",
  navigationLabel: "Điều hướng công khai",
  openMenu: "Mở menu",
  closeMenu: "Đóng menu",
  login: "Đăng nhập",
  memberArea: "Khu thành viên",
  checkingSession: "Đang kiểm tra đăng nhập",
  nav: [
    { label: "Giới thiệu", href: "/#gioi-thieu" },
    { label: "Các ban", href: "/#cac-ban" },
    { label: "Sự kiện", href: "/#su-kien" },
    { label: "Tuyển CTV", href: "/#tuyen-ctv" },
    { label: "Liên hệ", href: "/#lien-he" },
  ],
  eventsLink: { label: "Lịch sự kiện", href: "/events" },
  hero: {
    label: "Có nhau ở hậu trường. Cùng nhau làm nên sự kiện.",
    title: "Từ một ý tưởng,",
    titleAccent: "đến một sân khấu.",
    description:
      "FEVeID — nơi chúng mình cùng lên ý tưởng, cùng bắt tay thực hiện và cùng lưu lại những khoảnh khắc đáng nhớ.",
    primary: "Xem sự kiện",
    secondary: "Ứng tuyển CTV",
    image: "/landing/hero.svg",
    imageAlt: "Minh họa sân khấu với ánh đèn tím và những người làm sự kiện",
    imageCaption: "Hình minh họa · Chờ những khoảnh khắc thật của FEVeID",
    backdrop: "Phía sau mỗi khoảnh khắc",
    backstage: "là cả một tập thể.",
    scroll: "Khám phá FEVeID",
  },
  about: {
    label: "Về chúng mình",
    title: "Sự kiện có điểm kết thúc.\nKỷ niệm thì ở lại.",
    paragraphs: [
      "Chúng mình là FEVeID, câu lạc bộ tổ chức sự kiện. Từ những buổi lên ý tưởng đến lúc ánh đèn bật sáng, mỗi sự kiện là cơ hội để cùng học, cùng làm và hiểu nhau hơn.",
      "Bạn có thể bắt đầu bằng việc tham gia một sự kiện, tìm hiểu các ban, hoặc thử sức trong một đợt tuyển cộng tác viên.",
    ],
    image: "/landing/about.svg",
    imageAlt: "Minh họa những bàn tay cùng chuẩn bị một sự kiện",
    caption: "Mỗi người một vai trò. Cùng chung một nhịp.",
    statsNote: "Số liệu đang được CLB tổng hợp.",
    pendingValue: "Chờ cập nhật",
  },
  journey: {
    label: "Từ hậu trường đến sân khấu",
    title: "Hành trình\nmột sự kiện",
    description:
      "Không chỉ là ngày diễn ra. Đó còn là những lần cùng nhau chuẩn bị, thử lại và làm tốt hơn.",
    steps: [
      {
        title: "Bắt đầu từ ý tưởng",
        description:
          "Lắng nghe, trao đổi và tìm điều chúng mình muốn mang đến cho người tham dự.",
      },
      {
        title: "Cùng nhau chuẩn bị",
        description:
          "Lên kế hoạch, chia việc giữa các ban và ghép từng chi tiết thành một chương trình.",
      },
      {
        title: "Có mặt và hết mình",
        description:
          "Phối hợp ở từng vị trí, đón người tham dự và giữ nhịp cho sự kiện.",
      },
      {
        title: "Nhìn lại để đi tiếp",
        description:
          "Tổng kết, ghi nhận đóng góp và mang những điều học được đến sự kiện tiếp theo.",
      },
    ],
  },
  departments: {
    label: "Những người phía sau sự kiện",
    title: "Một tập thể.\nNhiều màu sắc.",
    description:
      "Mỗi ban đảm nhận một phần việc. Tìm nơi phù hợp để góp sức theo cách của bạn.",
    fallbackDescription:
      "Tìm hiểu vai trò của ban trong đợt tuyển cộng tác viên.",
    defaultImage: "/landing/ban-default.svg",
    loading: "Đang tải các ban",
    error: "Chưa tải được danh sách các ban. Bạn có thể thử lại.",
    empty: "Thông tin các ban sẽ được CLB cập nhật tại đây.",
  },
  achievements: {
    label: "Những dấu mốc cùng nhau",
    title: "Điều chúng mình\nmuốn lưu lại.",
    pending:
      "CLB đang bổ sung những thành tích và câu chuyện đã được xác nhận. Hẹn bạn ở những dấu mốc tiếp theo.",
    image: "/landing/achievement-1.svg",
    imageAlt: "Minh họa dải ruy băng lưu dấu kỷ niệm",
  },
  events: {
    label: "Hẹn gặp ở sự kiện",
    title: "Sự kiện nổi bật",
    description:
      "Ưu tiên những cuộc hẹn đang và sắp diễn ra, cùng các sự kiện đã khép lại.",
    all: "Xem tất cả sự kiện",
    detail: "Xem chi tiết",
    loading: "Đang tải sự kiện",
    error: "Chưa tải được sự kiện. Hãy thử lại hoặc mở lịch sự kiện.",
    partialError:
      "Một phần lịch sự kiện chưa tải được. Bạn có thể thử lại để xem đầy đủ.",
    empty:
      "Chưa có sự kiện công khai để giới thiệu. Hẹn bạn ở chương trình tiếp theo.",
    locationFallback: "Địa điểm sẽ được thông báo",
    fallbackImage: "/landing/event-default.svg",
    registrationOpen: "Đang nhận đăng ký",
    registrationClosed: "Hiện không nhận đăng ký",
  },
  testimonials: {
    label: "Chuyện của người trong cuộc",
    title: "Ở lại vì những người\ncùng mình làm nên chuyện.",
    pending: "Những lời chia sẻ thật từ thành viên sẽ sớm có mặt tại đây.",
  },
  recruitment: {
    label: "Một chỗ ở hậu trường dành cho bạn",
    title: "Lần tới,\ncùng làm nhé?",
    description:
      "Mang sự tò mò và tinh thần sẵn sàng học hỏi. Bắt đầu hành trình của bạn cùng FEVeID.",
    apply: "Ứng tuyển ngay",
    view: "Xem đợt tuyển",
    opens: "Nhận đơn từ",
    closes: "đến",
    departments: "Các ban đang tuyển",
    noDepartments: "Thông tin các ban tuyển dụng đang được cập nhật.",
    notAccepting:
      "Đợt tuyển hiện chưa nhận đơn. Xem thông tin để biết lịch nhận đơn.",
    empty: "Theo dõi fanpage để nhận thông báo đợt tuyển tiếp theo",
    loading: "Đang tải thông tin tuyển cộng tác viên",
    error: "Chưa tải được thông tin đợt tuyển. Bạn có thể thử lại.",
  },
  contact: {
    label: "Giữ liên lạc nhé",
    title: "Chuyện hay bắt đầu\ntừ một lời chào.",
    emailLabel: "Email",
    fanpageLabel: "Fanpage",
    addressLabel: "Địa chỉ",
    pending: "CLB đang cập nhật",
    socialLabel: "Kết nối với FEVeID",
    copyright: "FEVeID",
    backToTop: "Về đầu trang",
  },
  retry: "Thử lại",
};

// Để null khi chưa xác minh; không dùng số liệu minh họa như số liệu thật.
export const landingStats: {
  label: string;
  value: number | null;
  suffix?: string;
}[] = [
  { label: "Năm thành lập", value: null },
  { label: "Thành viên", value: null },
  { label: "Sự kiện đã tổ chức", value: null },
  { label: "Ban chuyên môn", value: null },
];

export const departmentImages: Record<string, string> = {
  // Ví dụ: "Ban Truyền thông": "/landing/ban-truyen-thong.webp",
};

export const landingAchievements: { title: string; description: string }[] = [];
export const landingTestimonials: {
  quote: string;
  name: string;
  role: string;
}[] = [];

export const landingContact: {
  email: string | null;
  fanpage: { label: string; href: string } | null;
  address: string | null;
  socials: { label: string; href: string }[];
} = { email: null, fanpage: null, address: null, socials: [] };
